package com.mertatan.miniredis;

import java.nio.charset.StandardCharsets;

public final class Resp {
    private static final String CRLF = "\r\n";

    private Resp() {
    }

    public static String simpleString(String s) {
        return "+" + s + CRLF;
    }

    public static String error(String message) {
        return "-ERR " + message + CRLF;
    }

    public static String wrongNumberOfArguments(String command) {
        return error("wrong number of arguments for '" + command + "' command");
    }

    public static String integer(long n) {
        return ":" + n + CRLF;
    }

    public static String bulkString(String s) {
        int byteLength = s.getBytes(StandardCharsets.UTF_8).length;
        return "$" + byteLength + CRLF + s + CRLF;
    }

    public static String nullBulkString() {
        return "$-1" + CRLF;
    }
}