package ru.mephi.finance.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import ru.mephi.finance.core.exception.ValidationException;

class CommandParserTest {
  private final CommandParser parser = new CommandParser();

  @Test
  void splitsNameArgumentsAndOptions() {
    ParsedCommand command = parser.parse("  EXPENSE Еда 300  обед  --date 2026-11-30 ");

    assertEquals("expense", command.name());
    assertEquals(List.of("Еда", "300", "обед"), command.args());
    assertEquals(Map.of("date", "2026-11-30"), command.options());
    assertEquals(Optional.of("2026-11-30"), command.option("date"));
  }

  @Test
  void keepsQuotedValuesTogether() {
    ParsedCommand command =
        parser.parse("stats --categories \"Еда, Коммунальные услуги\" 'Такси 24' \"\"");

    assertEquals(List.of("Такси 24", ""), command.args());
    assertEquals("Еда, Коммунальные услуги", command.options().get("categories"));
  }

  @Test
  void negativeNumbersAndQuotedDashesAreNotOptions() {
    ParsedCommand command = parser.parse("expense Еда -5 \"--не опция\"");

    assertEquals(List.of("Еда", "-5", "--не опция"), command.args());
    assertTrue(command.options().isEmpty());
  }

  @Test
  void rejectsMalformedLines() {
    assertThrows(ValidationException.class, () -> parser.parse("expense \"Еда 300"));
    assertThrows(ValidationException.class, () -> parser.parse("stats --from"));
    assertThrows(ValidationException.class, () -> parser.parse("stats --from --to 2026-01-01"));
    assertThrows(ValidationException.class, () -> parser.parse("stats --from a --from b"));
    assertThrows(ValidationException.class, () -> parser.parse("   "));
  }

  @Test
  void unknownOptionsAreUsageErrors() {
    ParsedCommand command = parser.parse("stats --colour red");

    assertThrows(UsageException.class, () -> command.allowOptions("from", "to"));
    command.allowOptions("colour");
  }
}
