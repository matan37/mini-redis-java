package com.mertatan.miniredis;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;


public class Client {
    public static void main(String[] args) throws IOException {
        try (Socket socket = new Socket("localhost", 6379);
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             OutputStream out = socket.getOutputStream();
             Scanner keyboard = new Scanner(System.in, StandardCharsets.UTF_8)) {

            System.out.println("Connected. Type commands (quit to exit):");
            while (true) {
                System.out.print("> ");
                String input = keyboard.nextLine().trim();
                if (input.equalsIgnoreCase("quit")) break;
                if (input.isEmpty()) continue;

                String encoded = encode(input);
                System.out.println("  sent: " + encoded.replace("\r\n", "\\r\\n"));
                out.write(encoded.getBytes(StandardCharsets.UTF_8));
                out.flush();

                System.out.println(readReply(in));
            }
        }
    }


    static String encode(String input) {
        String[] parts = input.split("\\s+");
        StringBuilder sb = new StringBuilder();
        sb.append('*').append(parts.length).append("\r\n");
        for (String part : parts) {
            int byteLength = part.getBytes(StandardCharsets.UTF_8).length;
            sb.append('$').append(byteLength).append("\r\n").append(part).append("\r\n");
        }
        return sb.toString();
    }

    static String readReply(BufferedReader in) throws IOException {
        String line = in.readLine();
        if (line == null) return "(connection closed)";

        return switch (line.charAt(0)) {
            case '+' -> line.substring(1);
            case '-' -> "(error) " + line.substring(1);
            case ':' -> "(integer) " + line.substring(1);
            case '$' -> line.equals("$-1") ? "(nil)" : "\"" + in.readLine() + "\"";
            default -> line;
        };
    }
}