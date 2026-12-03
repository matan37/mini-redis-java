package com.mertatan.miniredis.commands;

import java.util.List;

public interface Command {
    String execute(List<String> args);
}