package org.example;

import org.example.commands.CommandRegistry;

import java.io.*;
import java.net.ProtocolException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Server {
    private static final int PORT = 6379;

    private static final int MAX_KEYS = 3;   // TEST İÇİN 3. Test bitince 10_000 yap.

    public static void main(String[] args) throws IOException {
        DataStore store = new DataStore(MAX_KEYS);
        CommandRegistry registry = new CommandRegistry(store);
        startExpiryCleaner(store);

        try (ServerSocket serverSocket = new ServerSocket(PORT);
             ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {

            System.out.println("Mini Redis listening on port " + PORT + " (max keys: " + MAX_KEYS + ")");
            while (true) {
                Socket client = serverSocket.accept();
                System.out.println("Client connected: " + client.getRemoteSocketAddress());
                pool.submit(() -> handleClient(client, registry));
            }
        }
    }


    private static void startExpiryCleaner(DataStore store) {
        ScheduledExecutorService cleaner = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread t = new Thread(task, "expiry-cleaner");
            t.setDaemon(true);
            return t;
        });
        cleaner.scheduleAtFixedRate(() -> {
            int removed = store.removeExpiredKeys();
            if (removed > 0) {
                System.out.println("Expired " + removed + " key(s)");
            }
        }, 1, 1, TimeUnit.SECONDS);
    }

    private static void handleClient(Socket client, CommandRegistry registry) {
        try (client;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
             OutputStream out = client.getOutputStream()) {

            try {
                List<String> command;
                while ((command = RespParser.readCommand(in)) != null) {
                    if (command.isEmpty()) {
                        continue;
                    }
                    send(out, registry.execute(command));
                }
            } catch (ProtocolException e) {
                System.out.println("Protocol error: " + e.getMessage());
                send(out, Resp.error("Protocol error: " + e.getMessage()));
            }
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        }
        System.out.println("Client disconnected");
    }

    private static void send(OutputStream out, String reply) throws IOException {
        out.write(reply.getBytes(StandardCharsets.UTF_8));
        out.flush();
    }
}