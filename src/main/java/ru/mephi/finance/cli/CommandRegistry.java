package ru.mephi.finance.cli;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class CommandRegistry {
  private final Map<String, CommandSpec> commands = new LinkedHashMap<>();

  public void register(CommandSpec spec) {
    if (commands.putIfAbsent(spec.name(), spec) != null) {
      throw new IllegalArgumentException("Команда уже зарегистрирована: " + spec.name());
    }
  }

  public Optional<CommandSpec> find(String name) {
    return Optional.ofNullable(commands.get(name));
  }

  public Collection<CommandSpec> all() {
    return Collections.unmodifiableCollection(commands.values());
  }
}
