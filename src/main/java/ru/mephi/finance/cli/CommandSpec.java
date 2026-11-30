package ru.mephi.finance.cli;

import java.util.List;

public record CommandSpec(
    String name,
    Access access,
    String description,
    List<String> usage,
    List<String> notes,
    List<String> examples,
    CommandHandler handler) {

  public enum Access {
    ANY,
    GUEST,
    AUTHENTICATED
  }
}
