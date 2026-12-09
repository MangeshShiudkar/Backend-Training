package com.training.orders.order;

public record OrderEvent(String orderId, String category, int quantity) {
}