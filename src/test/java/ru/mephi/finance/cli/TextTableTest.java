package ru.mephi.finance.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TextTableTest {

  @Test
  void alignsColumnsByWidestCell() {
    String table =
        new TextTable("Категория", "Сумма")
            .alignRight(1)
            .addRow("Еда", "800.00")
            .addRow("Коммунальные услуги", "3,000.00")
            .render();

    assertEquals(
        String.join(
            "\n",
            "+---------------------+----------+",
            "| Категория           | Сумма    |",
            "+---------------------+----------+",
            "| Еда                 |   800.00 |",
            "| Коммунальные услуги | 3,000.00 |",
            "+---------------------+----------+"),
        table);
  }

  @Test
  void rejectsRowsOfWrongSize() {
    TextTable table = new TextTable("a", "b");

    assertTrue(table.isEmpty());
    assertThrows(IllegalArgumentException.class, () -> table.addRow("only one"));
  }
}
