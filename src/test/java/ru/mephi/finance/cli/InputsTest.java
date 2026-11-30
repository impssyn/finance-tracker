package ru.mephi.finance.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import ru.mephi.finance.cli.Inputs.AmountSplit;
import ru.mephi.finance.core.exception.ValidationException;
import ru.mephi.finance.core.model.OperationFilter;
import ru.mephi.finance.core.model.OperationType;

class InputsTest {
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-11-30T12:34:56Z"), ZoneOffset.UTC);
  private final CommandParser parser = new CommandParser();

  @Test
  void parsesBothDateFormats() {
    assertEquals(LocalDate.of(2026, 11, 30), Inputs.parseDate("2026-11-30"));
    assertEquals(LocalDate.of(2026, 11, 30), Inputs.parseDate("30.11.2026"));
  }

  @Test
  void rejectsInvalidDates() {
    assertThrows(ValidationException.class, () -> Inputs.parseDate("вчера"));
    assertThrows(ValidationException.class, () -> Inputs.parseDate("2026-02-30"));
    assertThrows(ValidationException.class, () -> Inputs.parseDate("31.02.2026"));
    assertThrows(ValidationException.class, () -> Inputs.parseDate(null));
  }

  @Test
  void parsesOperationTypeInBothLanguages() {
    assertEquals(OperationType.INCOME, Inputs.parseType("Income"));
    assertEquals(OperationType.EXPENSE, Inputs.parseType("расход"));
    assertThrows(ValidationException.class, () -> Inputs.parseType("gift"));
  }

  @Test
  void splitsMultiWordCategoryAtFirstNumber() {
    assertEquals(
        new AmountSplit("Коммунальные услуги", "3000", "за ноябрь"),
        Inputs.splitAtAmount(List.of("Коммунальные", "услуги", "3000", "за", "ноябрь")));
    assertEquals(new AmountSplit("Еда", "300", ""), Inputs.splitAtAmount(List.of("Еда", "300")));
    assertEquals(
        new AmountSplit("Еда", "300", "обед"), Inputs.splitAtAmount(List.of("300", "Еда", "обед")));
  }

  @Test
  void reportsMissingCategoryOrAmount() {
    assertThrows(UsageException.class, () -> Inputs.splitAtAmount(List.of()));
    assertThrows(UsageException.class, () -> Inputs.splitAtAmount(List.of("Еда")));
    assertThrows(UsageException.class, () -> Inputs.splitAtAmount(List.of("300")));
    assertThrows(UsageException.class, () -> Inputs.splitAtAmount(List.of("Еда", "много")));
  }

  @Test
  void buildsFilterFromOptionsAndArguments() {
    OperationFilter filter =
        Inputs.filter(parser.parse("stats Такси, Кино --categories \"Еда\" --from 01.11.2026"));

    assertEquals(Set.of("Еда", "Кино", "Такси"), filter.categories());
    assertEquals(LocalDate.of(2026, 11, 1), filter.from());
    assertThrows(
        ValidationException.class, () -> Inputs.filter(parser.parse("stats --categories \",\"")));
    assertThrows(
        ValidationException.class,
        () -> Inputs.filter(parser.parse("stats --from 2026-12-01 --to 2026-11-01")));
  }

  @Test
  void resolvesOperationDate() {
    LocalDateTime now = LocalDateTime.of(2026, 11, 30, 12, 34, 56);

    assertEquals(now, Inputs.operationDateTime(parser.parse("expense Еда 1"), CLOCK));
    assertEquals(
        now, Inputs.operationDateTime(parser.parse("expense Еда 1 --date 2026-11-30"), CLOCK));
    assertEquals(
        LocalDateTime.of(2026, 11, 1, 12, 0),
        Inputs.operationDateTime(parser.parse("expense Еда 1 --date 2026-11-01"), CLOCK));
    assertThrows(
        ValidationException.class,
        () -> Inputs.operationDateTime(parser.parse("expense Еда 1 --date 2026-12-01"), CLOCK));
  }
}
