package com.mertatan.miniredis.commands;

import com.mertatan.miniredis.DataStore;
import com.mertatan.miniredis.Resp;

import java.util.List;


public class ExpireCommand implements Command {
    private final DataStore store;

    public ExpireCommand(DataStore store) {
        this.store = store;
    }

    @Override
    public String execute(List<String> args) {
        if (args.size() != 2) {
            return Resp.wrongNumberOfArguments("expire");
        }
        long seconds;
        try {
            seconds = Long.parseLong(args.get(1));
        } catch (NumberFormatException e) {
            return Resp.error("value is not an integer or out of range");
        }


        if (seconds <= 0) {
            return Resp.integer(store.delete(args.get(0)) ? 1 : 0);
        }
        return Resp.integer(store.expire(args.get(0), seconds * 1000) ? 1 : 0);
    }
}