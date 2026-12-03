package com.mertatan.miniredis;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.net.ProtocolException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RespParserTest {

    private static BufferedReader input(String raw) {
        return new BufferedReader(new StringReader(raw));
    }

    @Test
    void parsesRespArray() throws IOException {
        List<String> command = RespParser.readCommand(input("*2\r\n$4\r\nECHO\r\n$5\r\nhello\r\n"));
        assertEquals(List.of("ECHO", "hello"), command);
    }

    @Test
    void parsesInlineCommand() throws IOException {
        List<String> command = RespParser.readCommand(input("SET  name   Mert\r\n"));
        assertEquals(List.of("SET", "name", "Mert"), command);
    }

    @Test
    void returnsEmptyListForBlankLine() throws IOException {
        assertEquals(List.of(), RespParser.readCommand(input("\r\n")));
    }

    @Test
    void returnsNullWhenClientDisconnects() throws IOException {
        assertNull(RespParser.readCommand(input("")));
    }

    @Test
    void lengthIsCountedInBytesNotCharacters() throws IOException {
        // "dünya" is 5 characters but 6 bytes in UTF-8 (ü takes 2 bytes)
        List<String> command = RespParser.readCommand(input("*1\r\n$6\r\ndünya\r\n"));
        assertEquals(List.of("dünya"), command);
    }

    @Test
    void rejectsWrongLength() {
        assertThrows(ProtocolException.class,
                () -> RespParser.readCommand(input("*1\r\n$9\r\nPING\r\n")));
    }

    @Test
    void rejectsMissingDollarSign() {
        assertThrows(ProtocolException.class,
                () -> RespParser.readCommand(input("*1\r\nPING\r\n")));
    }

    @Test
    void rejectsInvalidNumber() {
        assertThrows(ProtocolException.class,
                () -> RespParser.readCommand(input("*abc\r\n")));
    }
}
