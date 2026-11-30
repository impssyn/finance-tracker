package ru.mephi.finance.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.mephi.finance.core.exception.ValidationException;

class MoneyTest {

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "1500|1500.00",
        "99.9|99.90",
        "12,5|12.50",
        "63,000.50|63000.50",
        "1_000|1000.00",
        " 42 |42.00",
        "+7|7.00"
      })
  void parsesValidAmounts(String raw, String expected) {
    assertEquals(new BigDecimal(expected), Money.parse(raw));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "  ",
        "abc",
        "12x",
        "1.2.3",
        "0",
        "-5",
        "10.555",
        "9999999999999",
        "1,500",
        "12,345,678"
      })
  void rejectsInvalidAmounts(String raw) {
    assertThrows(ValidationException.class, () -> Money.parse(raw));
  }

  @Test
  void rejectsNull() {
    assertThrows(ValidationException.class, () -> Money.parse(null));
    assertThrows(ValidationException.class, () -> Money.normalize(null));
  }

  @Test
  void formatsWithThousandSeparators() {
    assertEquals("63,000.00", Money.format(new BigDecimal("63000")));
    assertEquals("-500.00", Money.format(new BigDecimal("-500")));
    assertEquals("0.50", Money.format(new BigDecimal("0.5")));
  }

  @Test
  void recognisesAmountLikeTokens() {
    assertTrue(Money.looksLikeAmount("3000"));
    assertTrue(Money.looksLikeAmount("-5"));
    assertTrue(Money.looksLikeAmount("1,5"));
    assertFalse(Money.looksLikeAmount("услуги"));
    assertFalse(Money.looksLikeAmount(null));
  }
}
