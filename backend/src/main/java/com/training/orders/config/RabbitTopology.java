package com.training.orders.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitTopology {
    public static final String ORDERS_EXCHANGE = "orders_exchange";
    public static final String INVENTORY_QUEUE = "inventory_orders_queue";
    public static final String ANALYTICS_QUEUE = "electronics_analytics_queue";
    public static final String DEAD_LETTER_EXCHANGE = "orders.dlx";
    public static final String DEAD_LETTER_QUEUE = "orders.dead-letter.queue";
    public static final String DEAD_LETTER_ROUTING_KEY = "order.invalid";

    @Bean
    Declarables rabbitDeclarables() {
        TopicExchange ordersExchange = new TopicExchange(ORDERS_EXCHANGE, false, false);
        TopicExchange deadLetterExchange = new TopicExchange(DEAD_LETTER_EXCHANGE, false, false);

        Queue inventoryQueue = QueueBuilder.nonDurable(INVENTORY_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
        Queue analyticsQueue = QueueBuilder.nonDurable(ANALYTICS_QUEUE).build();
        Queue deadLetterQueue = QueueBuilder.nonDurable(DEAD_LETTER_QUEUE).build();

        Binding inventoryBinding = BindingBuilder.bind(inventoryQueue)
                .to(ordersExchange)
                .with("order.created.*");
        Binding analyticsBinding = BindingBuilder.bind(analyticsQueue)
                .to(ordersExchange)
                .with("order.created.electronics");
        Binding deadLetterBinding = BindingBuilder.bind(deadLetterQueue)
                .to(deadLetterExchange)
                .with(DEAD_LETTER_ROUTING_KEY);

        return new Declarables(
                ordersExchange,
                deadLetterExchange,
                inventoryQueue,
                analyticsQueue,
                deadLetterQueue,
                inventoryBinding,
                analyticsBinding,
                deadLetterBinding);
    }
}