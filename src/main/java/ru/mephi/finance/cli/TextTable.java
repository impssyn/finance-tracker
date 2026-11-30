package ru.mephi.finance.cli;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class TextTable {
  private final List<String> headers;
  private final List<List<String>> rows = new ArrayList<>();
  private final Set<Integer> rightAligned = new HashSet<>();

  public TextTable(String... headers) {
    this.headers = List.of(headers);
  }

  public TextTable alignRight(int... columns) {
    for (int column : columns) {
      rightAligned.add(column);
    }
    return this;
  }

  public TextTable addRow(String... cells) {
    if (cells.length != headers.size()) {
      throw new IllegalArgumentException(
          "Ожидалось столбцов: " + headers.size() + ", получено: " + cells.length);
    }
    rows.add(List.of(cells));
    return this;
  }

  public boolean isEmpty() {
    return rows.isEmpty();
  }

  public String render() {
    int[] widths = new int[headers.size()];
    for (int i = 0; i < widths.length; i++) {
      widths[i] = headers.get(i).length();
      for (List<String> row : rows) {
        widths[i] = Math.max(widths[i], row.get(i).length());
      }
    }
    StringBuilder border = new StringBuilder("+");
    for (int width : widths) {
      border.append("-".repeat(width + 2)).append('+');
    }
    StringBuilder table = new StringBuilder();
    table.append(border).append('\n');
    appendRow(table, headers, widths, false);
    table.append(border).append('\n');
    for (List<String> row : rows) {
      appendRow(table, row, widths, true);
    }
    table.append(border);
    return table.toString();
  }

  private void appendRow(StringBuilder table, List<String> cells, int[] widths, boolean align) {
    table.append('|');
    for (int i = 0; i < widths.length; i++) {
      String cell = cells.get(i);
      String padding = " ".repeat(widths[i] - cell.length());
      boolean right = align && rightAligned.contains(i);
      table.append(' ').append(right ? padding + cell : cell + padding).append(" |");
    }
    table.append('\n');
  }
}
