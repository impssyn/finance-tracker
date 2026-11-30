package ru.mephi.finance.core.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record BudgetStatus(String category, BigDecimal limit, BigDecimal spent) {
  private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

  public BigDecimal remaining() {
    return limit.subtract(spent);
  }

  public BigDecimal usagePercent() {
    return spent.multiply(HUNDRED).divide(limit, 1, RoundingMode.HALF_UP);
  }

  public boolean isExceeded() {
    return spent.compareTo(limit) > 0;
  }

  public boolean isExhausted() {
    return spent.compareTo(limit) == 0;
  }

  public boolean isNearLimit(int thresholdPercent) {
    return spent.compareTo(limit) < 0
        && spent.multiply(HUNDRED).compareTo(limit.multiply(BigDecimal.valueOf(thresholdPercent)))
            >= 0;
  }
}
