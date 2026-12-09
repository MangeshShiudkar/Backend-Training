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
public class AnalyticsConsumer {
    private static final Logger logger = LoggerFactory.getLogger(AnalyticsConsumer.class);
    private final Set<String> processedOrders = ConcurrentHashMap.newKeySet();
    private final ActivityLogService activityLog;

    public AnalyticsConsumer(ActivityLogService activityLog) {
        this.activityLog = activityLog;
    }

    @RabbitListener(queues = RabbitTopology.ANALYTICS_QUEUE)
    public void process(OrderEvent order, Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        if (processedOrders.add(order.orderId())) {
            logger.info("Analytics Service: Recording high-value electronics sale for order {}", order.orderId());
            activityLog.record("Analytics Service", "INFO", "Recorded high-value electronics sale", order.orderId());
        } else {
            logger.info("Analytics Service: Skipping duplicate order {}", order.orderId());
            activityLog.record("Analytics Service", "INFO", "Skipped duplicate order", order.orderId());
        }
        channel.basicAck(deliveryTag, false);
    }
}