package org.example;

import java.io.*;
import java.net.ProtocolException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class Server {
    private static final int PORT = 6379;

    public static void main(String[] args) throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Mini Redis listening on port " + PORT);
            while (true) {
                Socket client = serverSocket.accept();
                System.out.println("Client connected: " + client.getRemoteSocketAddress());
                handleClient(client);
            }
        }
    }

    private static void handleClient(Socket client) throws IOException {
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
                    send(out, execute(command));
                }
            } catch (ProtocolException e) {
                // Like real Redis: tell the client what went wrong, then close the connection.
                System.out.println("Protocol error: " + e.getMessage());
                send(out, Resp.error("Protocol error: " + e.getMessage()));
            }
        }
        System.out.println("Client disconnected");
    }

    private static String execute(List<String> command) {
        String name = command.get(0).toUpperCase();

        return switch (name) {
            case "PING" -> command.size() == 1
                    ? Resp.simpleString("PONG")
                    : Resp.bulkString(command.get(1));
            case "ECHO" -> command.size() == 2
                    ? Resp.bulkString(command.get(1))
                    : Resp.error("wrong number of arguments for 'echo' command");
            default -> Resp.error("unknown command '" + command.get(0) + "'");
        };
    }

    private static void send(OutputStream out, String reply) throws IOException {
        out.write(reply.getBytes(StandardCharsets.UTF_8));
        out.flush();
    }
}