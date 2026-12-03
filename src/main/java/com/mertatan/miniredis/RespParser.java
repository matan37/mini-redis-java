package com.mertatan.miniredis;

import java.io.BufferedReader;
import java.io.IOException;
import java.net.ProtocolException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;


public final class RespParser {

    private RespParser() {
    }


    public static List<String> readCommand(BufferedReader in) throws IOException {
        String line = in.readLine();
        if (line == null) {
            return null;
        }
        if (line.isBlank()) {
            return List.of();
        }

        if (line.charAt(0) == '*') {
            return readArray(line, in);
        }
        return List.of(line.trim().split("\\s+"));
    }

    private static List<String> readArray(String header, BufferedReader in) throws IOException {
        int count = parseNumber(header.substring(1), header);
        List<String> args = new ArrayList<>(count);

        for (int i = 0; i < count; i++) {
            String lengthLine = in.readLine();
            if (lengthLine == null) {
                return null;
            }
            if (lengthLine.isEmpty() || lengthLine.charAt(0) != '$') {
                throw new ProtocolException("expected '$', got '" + lengthLine + "'");
            }
            int expectedLength = parseNumber(lengthLine.substring(1), lengthLine);

            String data = in.readLine();
            if (data == null) {
                return null;
            }
            int actualLength = data.getBytes(StandardCharsets.UTF_8).length;
            if (actualLength != expectedLength) {
                throw new ProtocolException("expected " + expectedLength + " bytes, got " + actualLength);
            }
            args.add(data);
        }
        return args;
    }

    private static int parseNumber(String text, String fullLine) throws ProtocolException {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new ProtocolException("invalid length in '" + fullLine + "'");
        }
    }
}