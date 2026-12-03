package org.example;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DataStore {
    private final Map<String, String> data = new ConcurrentHashMap<>();

    public void set(String key, String value) {
        data.put(key, value);
    }

    public String get(String key) {
        return data.get(key);
    }

    public boolean delete(String key) {
        return data.remove(key) != null;
    }

    // HATALI: oku, 1 ekle, yaz = 3 ayrı adım. İki thread aynı anda okursa bir artış kaybolur.
    public long incrementUnsafe(String key) {
        String current = data.get(key);
        long next = (current == null ? 0 : Long.parseLong(current)) + 1;
        data.put(key, String.valueOf(next));
        return next;
    }

    // DOĞRU: compute() oku + ekle + yaz işlemini TEK adımda (atomik) yapar.
    public long increment(String key) {
        String result = data.compute(key, (k, current) ->
                String.valueOf((current == null ? 0 : Long.parseLong(current)) + 1));
        return Long.parseLong(result);
    }
}