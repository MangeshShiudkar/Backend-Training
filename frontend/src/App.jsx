import React, { useState } from 'react';

const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080';

export default function App() {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [submission, setSubmission] = useState(null);
  const [error, setError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setSubmission(null);
    setIsSubmitting(true);

    try {
      const response = await fetch(`${API_URL}/api/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name, email }),
      });

      const body = await response.json();
      if (!response.ok) {
        throw new Error(body.message ?? 'Registration could not be submitted.');
      }

      setSubmission(body);
      setName('');
      setEmail('');
    } catch (requestError) {
      setError(requestError.message || 'Could not reach the registration service.');
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <main className="container">
      <h1>User Registration</h1>
      <p className="description">Enter a name and email address to register.</p>

      <form onSubmit={handleSubmit}>
        <label htmlFor="name">Name</label>
        <input
          autoComplete="name"
          id="name"
          name="name"
          onChange={(event) => setName(event.target.value)}
          required
          value={name}
        />

        <label htmlFor="email">Email</label>
        <input
          autoComplete="email"
          id="email"
          name="email"
          onChange={(event) => setEmail(event.target.value)}
          required
          type="email"
          value={email}
        />

        <button disabled={isSubmitting} type="submit">
          {isSubmitting ? 'Submitting…' : 'Register'}
        </button>
      </form>

      {error && <p className="message error" role="alert">{error}</p>}
      {submission && (
        <p className="message success" role="status">
          {submission.message} Event ID: {submission.eventId}
        </p>
      )}
    </main>
  );
}