package com.mertatan.miniredis;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataStoreTest {
    private FakeClock clock;
    private DataStore store;

    @BeforeEach
    void setUp() {
        clock = new FakeClock();
        store = new DataStore(100, clock);
    }



    @Test
    void getReturnsWhatWasSet() {
        store.set("name", "Mert");
        assertEquals("Mert", store.get("name"));
    }

    @Test
    void getReturnsNullForMissingKey() {
        assertNull(store.get("missing"));
    }

    @Test
    void setOverwritesExistingValue() {
        store.set("name", "Mert");
        store.set("name", "Ali");
        assertEquals("Ali", store.get("name"));
    }

    @Test
    void deleteReturnsTrueOnlyIfKeyExisted() {
        store.set("name", "Mert");
        assertTrue(store.delete("name"));
        assertFalse(store.delete("name"));
        assertNull(store.get("name"));
    }



    @Test
    void incrementStartsFromZero() {
        assertEquals(1, store.increment("counter"));
        assertEquals(2, store.increment("counter"));
    }

    @Test
    void incrementFailsOnNonNumericValue() {
        store.set("name", "Mert");
        assertThrows(NumberFormatException.class, () -> store.increment("name"));
    }



    @Test
    void keyDisappearsAfterItsTtl() {
        store.set("code", "1234", 10_000);

        clock.advance(Duration.ofSeconds(9));
        assertEquals("1234", store.get("code"));

        clock.advance(Duration.ofSeconds(1));
        assertNull(store.get("code"));
    }

    @Test
    void ttlSecondsFollowsRedisConventions() {
        store.set("forever", "x");
        store.set("temp", "y", 10_000);

        assertEquals(-1, store.ttlSeconds("forever"));
        assertEquals(10, store.ttlSeconds("temp"));
        assertEquals(-2, store.ttlSeconds("missing"));

        clock.advance(Duration.ofSeconds(4));
        assertEquals(6, store.ttlSeconds("temp"));
    }

    @Test
    void expireAddsTimeoutToExistingKey() {
        store.set("name", "Mert");
        assertTrue(store.expire("name", 5_000));
        assertFalse(store.expire("missing", 5_000));

        clock.advance(Duration.ofSeconds(5));
        assertNull(store.get("name"));
    }

    @Test
    void incrementKeepsExistingTtl() {
        store.set("counter", "5", 10_000);
        store.increment("counter");
        assertEquals(10, store.ttlSeconds("counter"));
    }

    @Test
    void activeExpirationRemovesKeysNobodyAsksFor() {
        store.set("a", "1", 1_000);
        store.set("b", "2", 1_000);
        store.set("c", "3");

        clock.advance(Duration.ofSeconds(2));

        assertEquals(2, store.removeExpiredKeys());
        assertEquals(1, store.size());
    }



    @Test
    void evictsLeastRecentlyUsedKeyWhenFull() {
        DataStore small = new DataStore(3, clock);
        small.set("a", "1");
        small.set("b", "2");
        small.set("c", "3");

        small.get("a");
        small.set("d", "4");

        assertNull(small.get("b"));
        assertEquals("1", small.get("a"));
        assertEquals("3", small.get("c"));
        assertEquals("4", small.get("d"));
        assertEquals(3, small.size());
        assertEquals(1, small.evictedKeys());
    }



    @Test
    void concurrentIncrementsAreNotLost() throws InterruptedException {
        int threads = 10;
        int incrementsPerThread = 1_000;
        List<Thread> workers = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            Thread t = new Thread(() -> {
                for (int j = 0; j < incrementsPerThread; j++) {
                    store.increment("counter");
                }
            });
            workers.add(t);
            t.start();
        }
        for (Thread t : workers) {
            t.join();
        }

        assertEquals(String.valueOf(threads * incrementsPerThread), store.get("counter"));
    }
}
