package ru.mephi.finance.cli;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record ParsedCommand(String name, List<String> args, Map<String, String> options) {

  public ParsedCommand {
    args = List.copyOf(args);
    options = Map.copyOf(options);
  }

  public Optional<String> option(String optionName) {
    return Optional.ofNullable(options.get(optionName));
  }

  public void allowOptions(String... allowed) {
    Set<String> known = Set.of(allowed);
    for (String option : options.keySet()) {
      if (!known.contains(option)) {
        throw new UsageException("Неизвестная опция --" + option);
      }
    }
  }

  public ParsedCommand shift() {
    return new ParsedCommand(name, args.subList(1, args.size()), options);
  }
}
