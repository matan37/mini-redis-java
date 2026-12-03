package org.example;

import java.time.Clock;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DataStore {
    private static final long NO_EXPIRY = -1;


    private record Entry(String value, long expiresAt) {
        boolean isExpired(long now) {
            return expiresAt != NO_EXPIRY && now >= expiresAt;
        }
    }

    private final Map<String, Entry> data = new ConcurrentHashMap<>();
    private final Clock clock;

    public DataStore() {
        this(Clock.systemUTC());
    }


    public DataStore(Clock clock) {
        this.clock = clock;
    }

    private long now() {
        return clock.millis();
    }

    public void set(String key, String value) {
        data.put(key, new Entry(value, NO_EXPIRY));
    }

    public void set(String key, String value, long ttlMillis) {
        data.put(key, new Entry(value, now() + ttlMillis));
    }

    public String get(String key) {
        Entry entry = data.get(key);
        if (entry == null) {
            return null;
        }

        if (entry.isExpired(now())) {
            data.remove(key, entry);
            return null;
        }
        return entry.value();
    }

    public boolean delete(String key) {
        Entry removed = data.remove(key);
        return removed != null && !removed.isExpired(now());
    }


    public long increment(String key) {
        long now = now();
        Entry result = data.compute(key, (k, current) -> {
            if (current == null || current.isExpired(now)) {
                return new Entry("1", NO_EXPIRY);
            }
            long next = Long.parseLong(current.value()) + 1;
            return new Entry(String.valueOf(next), current.expiresAt());
        });
        return Long.parseLong(result.value());
    }

    public boolean expire(String key, long ttlMillis) {
        long now = now();
        Entry result = data.computeIfPresent(key, (k, current) ->
                current.isExpired(now) ? null : new Entry(current.value(), now + ttlMillis));
        return result != null;
    }


    public long ttlSeconds(String key) {
        Entry entry = data.get(key);
        long now = now();
        if (entry == null || entry.isExpired(now)) {
            return -2;
        }
        if (entry.expiresAt() == NO_EXPIRY) {
            return -1;
        }
        long remainingMillis = entry.expiresAt() - now;
        return (remainingMillis + 500) / 1000;
    }

    // ACTIVE EXPIRATION: arka plandaki thread her saniye bunu çağırır.
    public int removeExpiredKeys() {
        long now = now();
        int removed = 0;
        Iterator<Map.Entry<String, Entry>> it = data.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().isExpired(now)) {
                it.remove();
                removed++;
            }
        }
        return removed;
    }
}