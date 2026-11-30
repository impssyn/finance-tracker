package ru.mephi.finance.cli;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import ru.mephi.finance.core.exception.ValidationException;
import ru.mephi.finance.core.model.Money;
import ru.mephi.finance.core.model.OperationFilter;
import ru.mephi.finance.core.model.OperationType;

public final class Inputs {
  private static final DateTimeFormatter DOTTED_DATE =
      DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT);

  private Inputs() {}

  public static LocalDate parseDate(String raw) {
    String text = raw == null ? "" : raw.trim();
    try {
      return text.contains(".") ? LocalDate.parse(text, DOTTED_DATE) : LocalDate.parse(text);
    } catch (DateTimeParseException e) {
      throw new ValidationException(
          "Некорректная дата '"
              + text
              + "': ожидается ГГГГ-ММ-ДД или ДД.ММ.ГГГГ, например 2026-11-30");
    }
  }

  public static OperationType parseType(String raw) {
    String text = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    return switch (text) {
      case "income", "доход", "доходы" -> OperationType.INCOME;
      case "expense", "расход", "расходы" -> OperationType.EXPENSE;
      default ->
          throw new ValidationException(
              "Неизвестный тип '" + text + "': укажите income (доход) или expense (расход)");
    };
  }

  public static Set<String> parseCategories(String raw) {
    Set<String> categories = new LinkedHashSet<>();
    for (String part : raw.split(",")) {
      if (!part.isBlank()) {
        categories.add(part.trim());
      }
    }
    if (categories.isEmpty()) {
      throw new ValidationException("Список категорий пуст: перечислите названия через запятую");
    }
    return categories;
  }

  // Позиционные аргументы - тоже список категорий: "stats Еда, Такси".
  public static OperationFilter filter(ParsedCommand command) {
    Set<String> categories = new LinkedHashSet<>();
    command.option("categories").ifPresent(value -> categories.addAll(parseCategories(value)));
    if (!command.args().isEmpty()) {
      categories.addAll(parseCategories(String.join(" ", command.args())));
    }
    LocalDate from = command.option("from").map(Inputs::parseDate).orElse(null);
    LocalDate to = command.option("to").map(Inputs::parseDate).orElse(null);
    return new OperationFilter(categories, from, to);
  }

  public static LocalDateTime operationDateTime(ParsedCommand command, Clock clock) {
    LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    if (command.option("date").isEmpty()) {
      return now;
    }
    LocalDate date = parseDate(command.option("date").get());
    if (date.isAfter(now.toLocalDate())) {
      throw new ValidationException("Дата операции не может быть в будущем: " + date);
    }
    return date.equals(now.toLocalDate()) ? now : date.atTime(LocalTime.NOON);
  }

  // "Коммунальные услуги 3000 за ноябрь": всё до первого числа - категория, после - описание.
  // Порядок "300 Еда" тоже понимаем.
  public static AmountSplit splitAtAmount(List<String> args) {
    if (args.isEmpty()) {
      throw new UsageException("Не указаны категория и сумма");
    }
    for (int i = 1; i < args.size(); i++) {
      if (Money.looksLikeAmount(args.get(i))) {
        return new AmountSplit(
            String.join(" ", args.subList(0, i)),
            args.get(i),
            String.join(" ", args.subList(i + 1, args.size())));
      }
    }
    if (Money.looksLikeAmount(args.get(0)) && args.size() > 1) {
      return new AmountSplit(
          args.get(1), args.get(0), String.join(" ", args.subList(2, args.size())));
    }
    if (Money.looksLikeAmount(args.get(0))) {
      throw new UsageException("Не указана категория");
    }
    throw new UsageException("Не указана сумма: ожидается число, например 1500 или 99.90");
  }

  public record AmountSplit(String category, String amount, String description) {}
}
