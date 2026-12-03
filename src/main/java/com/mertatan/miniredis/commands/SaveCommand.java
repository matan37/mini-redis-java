package com.mertatan.miniredis.commands;

import com.mertatan.miniredis.Persistence;
import com.mertatan.miniredis.Resp;

import java.io.IOException;
import java.util.List;


public class SaveCommand implements Command {
    private final Persistence persistence;

    public SaveCommand(Persistence persistence) {
        this.persistence = persistence;
    }

    @Override
    public String execute(List<String> args) {
        if (!args.isEmpty()) {
            return Resp.wrongNumberOfArguments("save");
        }
        try {
            persistence.save();
            return Resp.simpleString("OK");
        } catch (IOException e) {
            return Resp.error("save failed: " + e.getMessage());
        }
    }
}