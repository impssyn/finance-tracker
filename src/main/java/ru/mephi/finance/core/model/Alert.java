package ru.mephi.finance.core.model;

public record Alert(Type type, String message) {

  public enum Type {
    BUDGET_EXCEEDED(true),
    BUDGET_EXHAUSTED(false),
    BUDGET_NEAR_LIMIT(false),
    EXPENSES_EXCEED_INCOME(true),
    ZERO_BALANCE(false);

    private final boolean critical;

    Type(boolean critical) {
      this.critical = critical;
    }

    public boolean critical() {
      return critical;
    }
  }
}
