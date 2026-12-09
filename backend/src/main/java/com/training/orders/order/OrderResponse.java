package com.training.orders.order;

public record OrderResponse(String orderId, String routingKey, String message) {
}