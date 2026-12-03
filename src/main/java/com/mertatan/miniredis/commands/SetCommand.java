package com.mertatan.miniredis.commands;

import com.mertatan.miniredis.DataStore;
import com.mertatan.miniredis.Resp;

import java.util.List;


public class SetCommand implements Command {
    private final DataStore store;

    public SetCommand(DataStore store) {
        this.store = store;
    }

    @Override
    public String execute(List<String> args) {
        if (args.size() == 2) {
            store.set(args.get(0), args.get(1));
            return Resp.simpleString("OK");
        }

        if (args.size() == 4 && args.get(2).equalsIgnoreCase("EX")) {
            long seconds;
            try {
                seconds = Long.parseLong(args.get(3));
            } catch (NumberFormatException e) {
                return Resp.error("value is not an integer or out of range");
            }
            if (seconds <= 0) {
                return Resp.error("invalid expire time in 'set' command");
            }
            store.set(args.get(0), args.get(1), seconds * 1000);
            return Resp.simpleString("OK");
        }

        if (args.size() < 2) {
            return Resp.wrongNumberOfArguments("set");
        }
        return Resp.error("syntax error");
    }
}