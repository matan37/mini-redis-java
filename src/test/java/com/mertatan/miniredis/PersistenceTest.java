package com.mertatan.miniredis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class PersistenceTest {
    @TempDir
    Path tempDir;

    @Test
    void dataSurvivesSaveAndLoad() throws IOException {
        Path file = tempDir.resolve("dump.mrdb");

        DataStore before = new DataStore(100);
        before.set("name", "Mert");
        before.set("city", "Warszawa – Варшава");
        before.increment("counter");
        assertEquals(3, new Persistence(before, file).save());

        DataStore after = new DataStore(100);
        assertEquals(3, new Persistence(after, file).load());
        assertEquals("Mert", after.get("name"));
        assertEquals("Warszawa – Варшава", after.get("city"));
        assertEquals("1", after.get("counter"));
    }

    @Test
    void expiryTimeIsKeptAcrossRestart() throws IOException {
        Path file = tempDir.resolve("dump.mrdb");
        FakeClock clock = new FakeClock();

        DataStore before = new DataStore(100, clock);
        before.set("code", "1234", 60_000);
        new Persistence(before, file).save();

        clock.advance(Duration.ofSeconds(20));

        DataStore after = new DataStore(100, clock);
        new Persistence(after, file).load();
        assertEquals(40, after.ttlSeconds("code"));
    }

    @Test
    void keysThatExpiredWhileServerWasDownAreNotLoaded() throws IOException {
        Path file = tempDir.resolve("dump.mrdb");
        FakeClock clock = new FakeClock();

        DataStore before = new DataStore(100, clock);
        before.set("short", "x", 5_000);
        before.set("long", "y");
        new Persistence(before, file).save();

        clock.advance(Duration.ofSeconds(10));

        DataStore after = new DataStore(100, clock);
        assertEquals(1, new Persistence(after, file).load());
        assertNull(after.get("short"));
        assertEquals("y", after.get("long"));
    }

    @Test
    void missingFileMeansEmptyStore() throws IOException {
        DataStore store = new DataStore(100);
        assertEquals(0, new Persistence(store, tempDir.resolve("nope.mrdb")).load());
    }

    @Test
    void refusesToLoadAFileThatIsNotASnapshot() throws IOException {
        Path file = tempDir.resolve("dump.mrdb");
        Files.writeString(file, "this is not a snapshot");

        DataStore store = new DataStore(100);
        assertThrows(IOException.class, () -> new Persistence(store, file).load());
    }

    @Test
    void noTemporaryFileIsLeftBehind() throws IOException {
        Path file = tempDir.resolve("dump.mrdb");
        DataStore store = new DataStore(100);
        store.set("a", "1");
        new Persistence(store, file).save();

        assertTrue(Files.exists(file));
        assertFalse(Files.exists(tempDir.resolve("dump.mrdb.tmp")));
    }
}
