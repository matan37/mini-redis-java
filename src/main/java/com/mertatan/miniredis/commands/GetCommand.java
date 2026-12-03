package com.mertatan.miniredis.commands;

import com.mertatan.miniredis.DataStore;
import com.mertatan.miniredis.Resp;

import java.util.List;

public class GetCommand implements Command {
    private final DataStore store;

    public GetCommand(DataStore store) {
        this.store = store;
    }

    @Override
    public String execute(List<String> args) {
        if (args.size() != 1) {
            return Resp.wrongNumberOfArguments("get");
        }
        String value = store.get(args.get(0));
        return value == null ? Resp.nullBulkString() : Resp.bulkString(value);
    }
}