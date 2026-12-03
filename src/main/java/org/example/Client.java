package org.example;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class Client {
    public static void main(String[] args) throws IOException {
        try (Socket socket = new Socket("localhost", 6379);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             Scanner keyboard = new Scanner(System.in)) {

            System.out.println("Connected. Type commands (quit to exit):");
            while (true) {
                System.out.print("> ");
                String cmd = keyboard.nextLine();
                if (cmd.equalsIgnoreCase("quit")) break;
                out.println(cmd);
                System.out.println(in.readLine());
            }
        }
    }
}