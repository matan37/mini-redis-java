package org.example;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

public class Server {
    private static final int PORT = 6379;

    public static void main(String[] args) throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Mini Redis listening on port " + PORT);
            while (true) {
                Socket client = serverSocket.accept();          // TODO 1
                System.out.println("Client connected: " + client.getRemoteSocketAddress());
                handleClient(client);
            }
        }
    }

    private static void handleClient(Socket client) throws IOException {
        try (client;
             BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
             PrintWriter out = new PrintWriter(client.getOutputStream(), true)) {

            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] parts = line.split(" ", 2);
                String command = parts[0].toUpperCase();

                switch (command) {
                    case "PING" -> out.println("+PONG");
                    case "ECHO" -> {
                        if (parts.length < 2) {
                            out.println("-ERR wrong number of arguments for 'echo'");
                        } else {
                            out.println("+" + parts[1]);
                        }
                    }
                    default -> out.println("-ERR unknown command '" + parts[0] + "'");
                }
            }
        }
        System.out.println("Client disconnected");
    }
}