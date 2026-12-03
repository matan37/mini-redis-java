package org.example.commands;

import org.example.DataStore;
import org.example.Persistence;
import org.example.Resp;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CommandRegistry {
    private final Map<String, Command> commands = new HashMap<>();

    public CommandRegistry(DataStore store, Persistence persistence) {
        register("PING", new PingCommand());
        register("ECHO", new EchoCommand());
        register("SET", new SetCommand(store));
        register("GET", new GetCommand(store));
        register("DEL", new DelCommand(store));
        register("INCR", new IncrCommand(store));
        register("EXPIRE", new ExpireCommand(store));
        register("TTL", new TtlCommand(store));
        register("DBSIZE", new DbSizeCommand(store));
        register("SAVE", new SaveCommand(persistence));
    }

    private void register(String name, Command command) {
        commands.put(name, command);
    }

    public String execute(List<String> input) {
        String name = input.get(0);
        Command command = commands.get(name.toUpperCase());
        if (command == null) {
            return Resp.error("unknown command '" + name + "'");
        }
        return command.execute(input.subList(1, input.size()));
    }
}