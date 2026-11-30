package ru.mephi.finance.core.model;

import java.util.Objects;

public record User(String login, String passwordHash, String salt) {
  public User {
    Objects.requireNonNull(login, "login");
    Objects.requireNonNull(passwordHash, "passwordHash");
    Objects.requireNonNull(salt, "salt");
  }
}
