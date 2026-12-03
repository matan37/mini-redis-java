package com.mertatan.miniredis;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;


public class Persistence {
    private static final String MAGIC = "MINIREDIS1";

    private final DataStore store;
    private final Path file;

    public Persistence(DataStore store, Path file) {
        this.store = store;
        this.file = file;
    }


    public synchronized int save() throws IOException {

        DataStore.Snapshot snapshot = store.snapshot();


        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(Files.newOutputStream(tmp)))) {
            out.write(MAGIC.getBytes(StandardCharsets.US_ASCII));
            out.writeInt(snapshot.entries().size());
            for (Map.Entry<String, DataStore.Entry> e : snapshot.entries().entrySet()) {
                writeString(out, e.getKey());
                writeString(out, e.getValue().value());
                out.writeLong(e.getValue().expiresAt());
            }
        }


        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }

        store.markSaved(snapshot.changes());
        return snapshot.entries().size();
    }


    public void saveIfChanged() {
        if (!store.hasUnsavedChanges()) {
            return;
        }
        try {
            int count = save();
            System.out.println("Auto-saved " + count + " key(s) to " + file.getFileName());
        } catch (IOException e) {
            System.out.println("Auto-save failed: " + e.getMessage());
        }
    }

    public int load() throws IOException {
        if (!Files.exists(file)) {
            return 0;
        }
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(file)))) {

            byte[] magic = in.readNBytes(MAGIC.length());
            if (!MAGIC.equals(new String(magic, StandardCharsets.US_ASCII))) {
                throw new IOException(file + " is not a Mini Redis snapshot file");
            }

            int count = in.readInt();
            long now = store.now();
            int loaded = 0;
            for (int i = 0; i < count; i++) {
                String key = readString(in);
                String value = readString(in);
                long expiresAt = in.readLong();


                if (expiresAt != DataStore.NO_EXPIRY && expiresAt <= now) {
                    continue;
                }
                store.restore(key, value, expiresAt);
                loaded++;
            }
            return loaded;
        }
    }

    private static void writeString(DataOutputStream out, String s) throws IOException {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    private static String readString(DataInputStream in) throws IOException {
        int length = in.readInt();
        return new String(in.readNBytes(length), StandardCharsets.UTF_8);
    }
}