package com.mertatan.miniredis.commands;

import com.mertatan.miniredis.DataStore;
import com.mertatan.miniredis.Resp;

import java.util.List;

public class IncrCommand implements Command {
    private final DataStore store;

    public IncrCommand(DataStore store) {
        this.store = store;
    }

    @Override
    public String execute(List<String> args) {
        if (args.size() != 1) {
            return Resp.wrongNumberOfArguments("incr");
        }
        try {
            long value = store.increment(args.get(0));
            return Resp.integer(value);
        } catch (NumberFormatException e) {
            return Resp.error("value is not an integer or out of range");
        }
    }
}