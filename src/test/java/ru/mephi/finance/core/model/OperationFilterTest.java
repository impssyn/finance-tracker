package ru.mephi.finance.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import ru.mephi.finance.core.exception.ValidationException;

class OperationFilterTest {

  @Test
  void rejectsInvertedPeriod() {
    assertThrows(
        ValidationException.class,
        () -> OperationFilter.ofPeriod(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 1)));
  }

  @Test
  void normalisesCategories() {
    OperationFilter filter =
        new OperationFilter(new HashSet<>(Arrays.asList(" Еда ", "еда", "", null)), null, null);

    assertEquals(1, filter.categories().size());
    assertTrue(filter.acceptsCategory("ЕДА"));
    assertFalse(filter.acceptsCategory("Такси"));
    assertTrue(filter.hasCategories());
    assertFalse(filter.hasPeriod());
  }

  @Test
  void emptyFilterAcceptsEverything() {
    OperationFilter filter = OperationFilter.all();

    assertTrue(filter.acceptsCategory("Что угодно"));
    assertEquals(List.of(), filter.categoryList());
    assertEquals(Set.of(), filter.categories());
  }
}
