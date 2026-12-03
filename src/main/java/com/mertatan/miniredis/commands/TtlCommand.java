package com.mertatan.miniredis.commands;

import com.mertatan.miniredis.DataStore;
import com.mertatan.miniredis.Resp;

import java.util.List;


public class TtlCommand implements Command {
    private final DataStore store;

    public TtlCommand(DataStore store) {
        this.store = store;
    }

    @Override
    public String execute(List<String> args) {
        if (args.size() != 1) {
            return Resp.wrongNumberOfArguments("ttl");
        }
        return Resp.integer(store.ttlSeconds(args.get(0)));
    }
}