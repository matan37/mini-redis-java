package com.mertatan.miniredis.commands;

import com.mertatan.miniredis.Resp;

import java.util.List;

public class EchoCommand implements Command {

    @Override
    public String execute(List<String> args) {
        if (args.size() != 1) {
            return Resp.wrongNumberOfArguments("echo");
        }
        return Resp.bulkString(args.get(0));
    }
}