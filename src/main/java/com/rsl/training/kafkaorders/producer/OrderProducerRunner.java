package com.rsl.training.kafkaorders.producer;

import com.rsl.training.kafkaorders.event.OrderEvent;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.mode", havingValue = "producer")
public class OrderProducerRunner implements ApplicationRunner {
    private static final Logger logger = LoggerFactory.getLogger(OrderProducerRunner.class);

    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;

    @Value("${app.topic}")
    private String topic;

    public OrderProducerRunner(KafkaTemplate<String, OrderEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void run(ApplicationArguments arguments) throws Exception {
        String restaurantId = requiredOption(arguments, "restaurant-id");
        String customerId = requiredOption(arguments, "customer-id");
        String customerName = requiredOption(arguments, "customer-name");
        List<String> items = parseItems(requiredOption(arguments, "items"));
        String orderStatus = optionalOption(arguments, "order-status", "CREATED");

        OrderEvent event = new OrderEvent(
                UUID.randomUUID().toString(), restaurantId, customerId, customerName,
                items, Instant.now(), orderStatus);
        SendResult<String, OrderEvent> result = kafkaTemplate
                .send(topic, restaurantId, event)
                .get(30, TimeUnit.SECONDS);

        logger.info("Published order_id={} restaurant_id={} key={} partition={} offset={}",
                event.orderId(), restaurantId, restaurantId,
                result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
    }

    private static String requiredOption(ApplicationArguments arguments, String name) {
        return optionalOption(arguments, name, null);
    }

    private static String optionalOption(ApplicationArguments arguments, String name, String fallback) {
        List<String> values = arguments.getOptionValues(name);
        if (values == null || values.isEmpty() || values.get(0).isBlank()) {
            if (fallback != null) {
                return fallback;
            }
            throw new IllegalArgumentException("Missing required option --" + name);
        }
        return values.get(0);
    }

    private static List<String> parseItems(String itemList) {
        List<String> items = Arrays.stream(itemList.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .toList();
        if (items.isEmpty()) {
            throw new IllegalArgumentException("--items must contain at least one comma-separated item");
        }
        return items;
    }
}