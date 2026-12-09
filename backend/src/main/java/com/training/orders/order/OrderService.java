package com.training.orders.order;

import com.training.orders.activity.ActivityLogService;
import com.training.orders.config.RabbitTopology;
import java.util.UUID;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    private final RabbitTemplate rabbitTemplate;
    private final ActivityLogService activityLog;

    public OrderService(RabbitTemplate rabbitTemplate, ActivityLogService activityLog) {
        this.rabbitTemplate = rabbitTemplate;
        this.activityLog = activityLog;
    }

    public OrderResponse placeOrder(OrderRequest request) {
        String orderId = UUID.randomUUID().toString();
        String routingKey = "order.created." + request.category();
        OrderEvent event = new OrderEvent(orderId, request.category(), request.quantity());

        rabbitTemplate.convertAndSend(
                RabbitTopology.ORDERS_EXCHANGE,
                routingKey,
                event,
                message -> {
                    message.getMessageProperties().setMessageId(orderId);
                    return message;
                });
            activityLog.record("Order Service", "INFO", "Published " + routingKey + " with quantity " + request.quantity(), orderId);

        return new OrderResponse(orderId, routingKey, "Order accepted for asynchronous processing");
    }
}