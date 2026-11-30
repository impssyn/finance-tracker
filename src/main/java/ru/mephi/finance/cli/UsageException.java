package ru.mephi.finance.cli;

import ru.mephi.finance.core.exception.ValidationException;

/** Неверный набор аргументов: вместе с ошибкой ConsoleApp показывает формат команды. */
public class UsageException extends ValidationException {
  private static final long serialVersionUID = 1L;

  public UsageException(String message) {
    super(message);
  }
}
