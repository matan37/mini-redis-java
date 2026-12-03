package org.example.commands;

import org.example.DataStore;
import org.example.Resp;

import java.util.List;

public class DelCommand implements Command {
    private final DataStore store;

    public DelCommand(DataStore store) {
        this.store = store;
    }

    @Override
    public String execute(List<String> args) {
        if (args.isEmpty()) {
            return Resp.wrongNumberOfArguments("del");
        }
        int deleted = 0;
        for (String key : args) {
            if (store.delete(key)) {
                deleted++;
            }
        }
        return Resp.integer(deleted);
    }
}