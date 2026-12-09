package com.training.orders.activity;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

@Service
public class ActivityLogService {
    private static final int MAX_ENTRIES = 100;
    private final AtomicLong sequence = new AtomicLong();
    private final ArrayDeque<ActivityEntry> entries = new ArrayDeque<>();

    public synchronized void record(String service, String level, String message, String orderId) {
        entries.addFirst(new ActivityEntry(
                sequence.incrementAndGet(),
                Instant.now(),
                service,
                level,
                message,
                orderId));
        while (entries.size() > MAX_ENTRIES) {
            entries.removeLast();
        }
    }

    public synchronized List<ActivityEntry> recent() {
        return List.copyOf(entries);
    }

    public record ActivityEntry(long id, Instant timestamp, String service, String level, String message, String orderId) {
    }
}