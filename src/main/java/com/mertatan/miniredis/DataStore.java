package com.mertatan.miniredis;

import java.time.Clock;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public class DataStore {
    static final long NO_EXPIRY = -1;


    record Entry(String value, long expiresAt) {
        boolean isExpired(long now) {
            return expiresAt != NO_EXPIRY && now >= expiresAt;
        }
    }


    record Snapshot(Map<String, Entry> entries, long changes) {
    }

    private final Map<String, Entry> data;
    private final Clock clock;
    private long evictedKeys = 0;
    private long changes = 0;

    public DataStore(int maxKeys) {
        this(maxKeys, Clock.systemUTC());
    }

    public DataStore(int maxKeys, Clock clock) {
        this.clock = clock;

        this.data = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, DataStore.Entry> eldest) {
                if (size() > maxKeys) {
                    evictedKeys++;
                    changes++;
                    System.out.println("Evicted key '" + eldest.getKey() + "' (LRU)");
                    return true;
                }
                return false;
            }
        };
    }

    long now() {
        return clock.millis();
    }



    public synchronized void set(String key, String value) {
        data.put(key, new Entry(value, NO_EXPIRY));
        changes++;
    }

    public synchronized void set(String key, String value, long ttlMillis) {
        data.put(key, new Entry(value, now() + ttlMillis));
        changes++;
    }

    public synchronized String get(String key) {
        Entry entry = data.get(key);
        if (entry == null) {
            return null;
        }
        if (entry.isExpired(now())) {   // lazy expiration
            data.remove(key);
            changes++;
            return null;
        }
        return entry.value();
    }

    public synchronized boolean delete(String key) {
        Entry removed = data.remove(key);
        if (removed == null) {
            return false;
        }
        changes++;
        return !removed.isExpired(now());
    }

    public synchronized long increment(String key) {
        long now = now();
        Entry current = data.get(key);
        long next;
        long expiresAt;
        if (current == null || current.isExpired(now)) {
            next = 1;
            expiresAt = NO_EXPIRY;
        } else {
            next = Long.parseLong(current.value()) + 1;
            expiresAt = current.expiresAt();
        }
        data.put(key, new Entry(String.valueOf(next), expiresAt));
        changes++;
        return next;
    }

    public synchronized boolean expire(String key, long ttlMillis) {
        long now = now();
        Entry current = data.get(key);
        if (current == null) {
            return false;
        }
        if (current.isExpired(now)) {
            data.remove(key);
            changes++;
            return false;
        }
        data.put(key, new Entry(current.value(), now + ttlMillis));
        changes++;
        return true;
    }


    public synchronized long ttlSeconds(String key) {
        Entry entry = data.get(key);
        long now = now();
        if (entry == null || entry.isExpired(now)) {
            return -2;
        }
        if (entry.expiresAt() == NO_EXPIRY) {
            return -1;
        }
        return (entry.expiresAt() - now + 500) / 1000;
    }

    public synchronized int size() {
        return data.size();
    }

    public synchronized long evictedKeys() {
        return evictedKeys;
    }


    public synchronized int removeExpiredKeys() {
        long now = now();
        int removed = 0;
        Iterator<Map.Entry<String, Entry>> it = data.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().isExpired(now)) {
                it.remove();
                removed++;
            }
        }
        changes += removed;
        return removed;
    }


    synchronized Snapshot snapshot() {
        return new Snapshot(new LinkedHashMap<>(data), changes);
    }


    synchronized void markSaved(long savedChanges) {
        changes -= savedChanges;
    }

    synchronized boolean hasUnsavedChanges() {
        return changes > 0;
    }


    synchronized void restore(String key, String value, long expiresAt) {
        data.put(key, new Entry(value, expiresAt));
    }
}