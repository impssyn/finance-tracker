package ru.mephi.finance.core.model;

public enum OperationType {
  INCOME("доход", "доходов"),
  EXPENSE("расход", "расходов");

  private final String title;
  private final String genitivePlural;

  OperationType(String title, String genitivePlural) {
    this.title = title;
    this.genitivePlural = genitivePlural;
  }

  public String title() {
    return title;
  }

  public String genitivePlural() {
    return genitivePlural;
  }
}
