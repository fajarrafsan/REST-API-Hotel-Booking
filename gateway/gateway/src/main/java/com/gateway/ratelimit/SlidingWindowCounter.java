package com.gateway.ratelimit;

import java.util.concurrent.ConcurrentLinkedDeque;

public class SlidingWindowCounter {

    private final int maxRequests;
    private final long windowMillis;
    private final ConcurrentLinkedDeque<Long> timestamps = new ConcurrentLinkedDeque<>();

    public SlidingWindowCounter(int maxRequests, long windowMillis) {
        this.maxRequests = maxRequests;
        this.windowMillis = windowMillis;
    }

    public synchronized boolean tryConsume() {
        long now = System.currentTimeMillis();

        // Buang timestamp yang sudah lewat window
        while (!timestamps.isEmpty() && timestamps.peekFirst() < now - windowMillis) {
            timestamps.pollFirst();
        }

        if (timestamps.size() < maxRequests) {
            timestamps.addLast(now);
            return true;
        }

        return false;
    }

    public synchronized boolean isIdle(long windowMillis) {
        long now = System.currentTimeMillis();
        while (!timestamps.isEmpty() && timestamps.peekFirst() < now - windowMillis) {
            timestamps.pollFirst();
        }
        return timestamps.isEmpty();
    }
}
