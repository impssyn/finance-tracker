package ru.mephi.finance.cli;

@FunctionalInterface
public interface CommandHandler {
  void handle(ParsedCommand command, AppContext context);
}
