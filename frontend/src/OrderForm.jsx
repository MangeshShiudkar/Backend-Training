import { useEffect, useState } from 'react';

function OrderForm() {
  const [category, setCategory] = useState('electronics');
  const [quantity, setQuantity] = useState(1);
  const [order, setOrder] = useState(null);
  const [error, setError] = useState('');
  const [pending, setPending] = useState(false);
  const [activity, setActivity] = useState([]);
  const [activityStatus, setActivityStatus] = useState('connecting');

  useEffect(() => {
    let active = true;
    let timer;

    async function refreshActivity() {
      try {
        const response = await fetch('/api/activity');
        if (!response.ok) throw new Error('Activity service unavailable');
        const entries = await response.json();
        if (active) {
          setActivity((current) => {
            const unchanged = current.length === entries.length
              && current.every((entry, index) => entry.id === entries[index].id);
            return unchanged ? current : entries;
          });
          setActivityStatus('live');
        }
      } catch {
        if (active) setActivityStatus('offline');
      }

      if (active) timer = window.setTimeout(refreshActivity, 1000);
    }

    refreshActivity();
    return () => {
      active = false;
      window.clearTimeout(timer);
    };
  }, []);

  async function submitOrder(event) {
    event.preventDefault();
    setPending(true);
    setError('');
    setOrder(null);

    try {
      const response = await fetch('/api/orders', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ category, quantity: Number(quantity) }),
      });
      const result = await response.json();

      if (!response.ok) {
        throw new Error(result.message || 'The order could not be submitted.');
      }

      setOrder(result);
    } catch (submitError) {
      setError(submitError.message || 'Could not reach the order service.');
    } finally {
      setPending(false);
    }
  }

  return (
    <main className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">RABBITMQ ASSIGNMENT</p>
          <h1>Order processing</h1>
          <p className="intro">Place an order and follow it through the services.</p>
        </div>
        <span className={`connection-state ${activityStatus}`}>
          <span className="state-dot" />
          {activityStatus === 'live' ? 'Activity connected' : activityStatus === 'offline' ? 'Backend unavailable' : 'Connecting'}
        </span>
      </header>

      <div className="workspace">
        <section className="panel order-panel" aria-labelledby="order-title">
          <div className="panel-heading">
            <p className="section-label">01 / ORDER SERVICE</p>
            <h2 id="order-title">Place an order</h2>
          </div>

          <form onSubmit={submitOrder}>
            <label htmlFor="category">Category</label>
            <select
              id="category"
              value={category}
              onChange={(event) => setCategory(event.target.value)}
            >
              <option value="electronics">Electronics</option>
              <option value="clothing">Clothing</option>
            </select>

            <label htmlFor="quantity">Quantity</label>
            <input
              id="quantity"
              type="number"
              min="1"
              max="999"
              step="1"
              value={quantity}
              onChange={(event) => setQuantity(event.target.value)}
              required
            />

            <div className="route-preview">
              <span>Routing key</span>
              <code>order.created.{category}</code>
            </div>

            <button type="submit" disabled={pending || Number(quantity) < 1}>
              {pending ? 'Submitting...' : 'Submit order'}
            </button>
          </form>

          {order && (
            <div className="result" role="status">
              <strong>Order accepted</strong>
              <span>{order.orderId}</span>
            </div>
          )}
          {error && <p className="error" role="alert">{error}</p>}
        </section>

        <section className="panel activity-panel" aria-labelledby="activity-title">
          <div className="activity-heading">
            <div>
              <p className="section-label">02 / MESSAGE ACTIVITY</p>
              <h2 id="activity-title">Service logs</h2>
            </div>
            <span className="entry-count">{activity.length} {activity.length === 1 ? 'event' : 'events'}</span>
          </div>

          {activity.length === 0 ? (
            <div className="empty-state">
              <p>No events yet</p>
              <span>Submit an order to see publisher and consumer activity here.</span>
            </div>
          ) : (
            <ol className="activity-list" aria-live="polite">
              {activity.map((entry) => (
                <li className={`activity-entry ${entry.level.toLowerCase()}`} key={entry.id}>
                  <time dateTime={entry.timestamp}>
                    {new Date(entry.timestamp).toLocaleTimeString([], {
                      hour: '2-digit',
                      minute: '2-digit',
                      second: '2-digit',
                    })}
                  </time>
                  <div className="entry-content">
                    <div className="entry-title">
                      <span className={`service-tag ${entry.serviceClass || entry.service.toLowerCase().replaceAll(' ', '-')}`}>
                        {entry.service}
                      </span>
                      <span className={`level-tag ${entry.level.toLowerCase()}`}>{entry.level}</span>
                    </div>
                    <p>{entry.message}</p>
                    <code>Order {entry.orderId}</code>
                  </div>
                </li>
              ))}
            </ol>
          )}
        </section>
      </div>
    </main>
  );
}

export default OrderForm;