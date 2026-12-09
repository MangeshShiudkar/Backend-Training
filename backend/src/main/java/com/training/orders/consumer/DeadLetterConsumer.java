package com.training.orders.consumer;

import com.rabbitmq.client.Channel;
import com.training.orders.activity.ActivityLogService;
import com.training.orders.config.RabbitTopology;
import com.training.orders.order.OrderEvent;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class DeadLetterConsumer {
    private static final Logger logger = LoggerFactory.getLogger(DeadLetterConsumer.class);
    private final ActivityLogService activityLog;

    public DeadLetterConsumer(ActivityLogService activityLog) {
        this.activityLog = activityLog;
    }

    @RabbitListener(queues = RabbitTopology.DEAD_LETTER_QUEUE)
    public void process(OrderEvent order, Message message, Channel channel) throws IOException {
        logger.error("Error Logger: Invalid order {} routed to DLX", order.orderId());
        activityLog.record("Error Logger", "ERROR", "Invalid order routed to DLX", order.orderId());
        channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
    }
}