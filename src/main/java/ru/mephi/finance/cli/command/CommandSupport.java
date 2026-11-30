package ru.mephi.finance.cli.command;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import ru.mephi.finance.cli.AppContext;
import ru.mephi.finance.cli.ReportRenderer;
import ru.mephi.finance.cli.UsageException;
import ru.mephi.finance.core.exception.ValidationException;
import ru.mephi.finance.core.model.Alert;
import ru.mephi.finance.core.model.Money;

final class CommandSupport {
  private CommandSupport() {}

  static void printAlerts(AppContext context, List<Alert> alerts) {
    if (!alerts.isEmpty()) {
      context.console().println(ReportRenderer.alerts(alerts));
    }
  }

  static void printBalance(AppContext context) {
    context.console().println("Баланс: " + Money.format(context.session().wallet().balance()));
  }

  static Path filePath(List<String> parts) {
    if (parts.isEmpty()) {
      throw new UsageException("Не указан путь к файлу");
    }
    return filePath(String.join(" ", parts));
  }

  static Path filePath(String raw) {
    if (raw.isBlank()) {
      throw new ValidationException("Не указан путь к файлу");
    }
    try {
      return Path.of(raw.trim());
    } catch (InvalidPathException e) {
      throw new ValidationException("Некорректный путь к файлу: " + raw);
    }
  }

  static void requireNoArgs(List<String> args) {
    if (!args.isEmpty()) {
      throw new UsageException("Лишние аргументы: " + String.join(" ", args));
    }
  }
}
