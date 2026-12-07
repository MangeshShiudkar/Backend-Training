package com.rsl.training.kafkaorders.event;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;

public record OrderEvent(
        @JsonProperty("order_id") String orderId,
        @JsonProperty("restaurant_id") String restaurantId,
        @JsonProperty("customer_id") String customerId,
        @JsonProperty("customer_name") String customerName,
        List<String> items,
        @JsonProperty("order_time") Instant orderTime,
        @JsonProperty("order_status") String orderStatus) {
}