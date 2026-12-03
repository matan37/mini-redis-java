package com.mertatan.miniredis.commands;

import com.mertatan.miniredis.DataStore;
import com.mertatan.miniredis.Resp;

import java.util.List;


public class DbSizeCommand implements Command {
    private final DataStore store;

    public DbSizeCommand(DataStore store) {
        this.store = store;
    }

    @Override
    public String execute(List<String> args) {
        if (!args.isEmpty()) {
            return Resp.wrongNumberOfArguments("dbsize");
        }
        return Resp.integer(store.size());
    }
}