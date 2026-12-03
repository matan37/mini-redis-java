package org.example.commands;

import org.example.DataStore;
import org.example.Resp;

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