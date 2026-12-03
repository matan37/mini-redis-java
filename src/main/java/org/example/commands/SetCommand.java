package org.example.commands;

import org.example.DataStore;
import org.example.Resp;

import java.util.List;

public class SetCommand implements Command {
    private final DataStore store;

    public SetCommand(DataStore store) {
        this.store = store;
    }

    @Override
    public String execute(List<String> args) {
        if (args.size() != 2) {
            return Resp.wrongNumberOfArguments("set");
        }
        store.set(args.get(0), args.get(1));
        return Resp.simpleString("OK");
    }
}