package org.example.commands;

import org.example.Resp;

import java.util.List;

public class PingCommand implements Command {

    @Override
    public String execute(List<String> args) {
        return switch (args.size()) {
            case 0 -> Resp.simpleString("PONG");
            case 1 -> Resp.bulkString(args.get(0));
            default -> Resp.wrongNumberOfArguments("ping");
        };
    }
}