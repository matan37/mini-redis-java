package com.mertatan.miniredis;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class StressTest {
    private static final int CLIENTS = 10;
    private static final int INCREMENTS_PER_CLIENT = 1000;

    public static void main(String[] args) throws Exception {
        send("DEL counter");

        List<Thread> threads = new ArrayList<>();
        long start = System.currentTimeMillis();

        for (int i = 0; i < CLIENTS; i++) {
            Thread t = new Thread(() -> {
                try (Socket socket = new Socket("localhost", 6379);
                     BufferedReader in = new BufferedReader(
                             new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                     OutputStream out = socket.getOutputStream()) {

                    byte[] incr = Client.encode("INCR counter").getBytes(StandardCharsets.UTF_8);
                    for (int j = 0; j < INCREMENTS_PER_CLIENT; j++) {
                        out.write(incr);
                        out.flush();
                        in.readLine();
                    }
                } catch (IOException e) {
                    System.out.println("Client failed: " + e.getMessage());
                }
            });
            threads.add(t);
            t.start();
        }

        for (Thread t : threads) {
            t.join();
        }
        long elapsed = System.currentTimeMillis() - start;

        String result = send("GET counter");
        int expected = CLIENTS * INCREMENTS_PER_CLIENT;
        System.out.println("Expected: " + expected);
        System.out.println("Actual:   " + result);
        System.out.println("Lost updates: " + (expected - Integer.parseInt(result.replace("\"", ""))));
        System.out.println("Time: " + elapsed + " ms");
    }

    private static String send(String command) throws IOException {
        try (Socket socket = new Socket("localhost", 6379);
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             OutputStream out = socket.getOutputStream()) {
            out.write(Client.encode(command).getBytes(StandardCharsets.UTF_8));
            out.flush();
            return Client.readReply(in);
        }
    }
}