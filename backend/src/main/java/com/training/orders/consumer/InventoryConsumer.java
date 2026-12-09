package com.training.orders.consumer;

import com.rabbitmq.client.Channel;
import com.training.orders.activity.ActivityLogService;
import com.training.orders.config.RabbitTopology;
import com.training.orders.order.OrderEvent;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class InventoryConsumer {
    private static final Logger logger = LoggerFactory.getLogger(InventoryConsumer.class);
    private final Set<String> processedOrders = ConcurrentHashMap.newKeySet();
    private final ActivityLogService activityLog;

    public InventoryConsumer(ActivityLogService activityLog) {
        this.activityLog = activityLog;
    }

    @RabbitListener(queues = RabbitTopology.INVENTORY_QUEUE)
    public void process(OrderEvent order, Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        if (processedOrders.contains(order.orderId())) {
            channel.basicAck(deliveryTag, false);
            logger.info("Inventory Service: Skipping duplicate order {}", order.orderId());
            activityLog.record("Inventory Service", "INFO", "Skipped duplicate order", order.orderId());
            return;
        }

        if (order.quantity() < 0) {
            logger.warn("Inventory Service: Rejecting invalid order {} with quantity {}", order.orderId(), order.quantity());
            activityLog.record("Inventory Service", "WARN", "Rejected invalid quantity " + order.quantity() + "; sent to dead-letter queue", order.orderId());
            channel.basicReject(deliveryTag, false);
            return;
        }

        if (processedOrders.add(order.orderId())) {
            logger.info("Inventory Service: Reserved {} item(s) for order {}", order.quantity(), order.orderId());
            activityLog.record("Inventory Service", "INFO", "Reserved " + order.quantity() + " item(s)", order.orderId());
        } else {
            logger.info("Inventory Service: Skipping duplicate order {}", order.orderId());
            activityLog.record("Inventory Service", "INFO", "Skipped duplicate order", order.orderId());
        }
        channel.basicAck(deliveryTag, false);
    }
}