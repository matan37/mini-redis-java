package com.mertatan.miniredis.commands;

import com.mertatan.miniredis.DataStore;
import com.mertatan.miniredis.Persistence;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;


class CommandRegistryTest {
    @TempDir
    Path tempDir;

    private CommandRegistry registry;
    private Path dumpFile;

    @BeforeEach
    void setUp() {
        DataStore store = new DataStore(100);
        dumpFile = tempDir.resolve("dump.mrdb");
        registry = new CommandRegistry(store, new Persistence(store, dumpFile));
    }

    private String run(String... words) {
        return registry.execute(List.of(words));
    }

    @Test
    void ping() {
        assertEquals("+PONG\r\n", run("PING"));
        assertEquals("$5\r\nhello\r\n", run("PING", "hello"));
    }

    @Test
    void commandNamesAreCaseInsensitive() {
        assertEquals("+PONG\r\n", run("ping"));
        assertEquals("+PONG\r\n", run("PiNg"));
    }

    @Test
    void commandNamesWorkOnATurkishComputer() {

        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertEquals("+PONG\r\n", run("ping"));
            assertEquals(":1\r\n", run("incr", "visits"));
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void setThenGet() {
        assertEquals("+OK\r\n", run("SET", "name", "Mert"));
        assertEquals("$4\r\nMert\r\n", run("GET", "name"));
    }

    @Test
    void getMissingKeyReturnsNil() {
        assertEquals("$-1\r\n", run("GET", "missing"));
    }

    @Test
    void delReturnsNumberOfDeletedKeys() {
        run("SET", "a", "1");
        run("SET", "b", "2");
        assertEquals(":2\r\n", run("DEL", "a", "b", "missing"));
    }

    @Test
    void incr() {
        assertEquals(":1\r\n", run("INCR", "counter"));
        assertEquals(":2\r\n", run("INCR", "counter"));

        run("SET", "name", "Mert");
        assertEquals("-ERR value is not an integer or out of range\r\n", run("INCR", "name"));
    }

    @Test
    void setWithExpiry() {
        assertEquals("+OK\r\n", run("SET", "code", "1234", "EX", "60"));
        assertEquals(":60\r\n", run("TTL", "code"));
        assertEquals("-ERR invalid expire time in 'set' command\r\n", run("SET", "code", "1", "EX", "0"));
        assertEquals("-ERR syntax error\r\n", run("SET", "code", "1", "PX", "5"));
    }

    @Test
    void wrongNumberOfArguments() {
        assertEquals("-ERR wrong number of arguments for 'get' command\r\n", run("GET"));
        assertEquals("-ERR wrong number of arguments for 'set' command\r\n", run("SET", "only-key"));
    }

    @Test
    void unknownCommand() {
        assertEquals("-ERR unknown command 'FLY'\r\n", run("FLY"));
    }

    @Test
    void dbsize() {
        run("SET", "a", "1");
        run("SET", "b", "2");
        assertEquals(":2\r\n", run("DBSIZE"));
    }

    @Test
    void saveWritesTheSnapshotFile() {
        run("SET", "a", "1");
        assertEquals("+OK\r\n", run("SAVE"));
        assertTrue(Files.exists(dumpFile));
    }
}