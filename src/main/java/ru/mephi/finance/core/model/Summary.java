package ru.mephi.finance.core.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record Summary(
    OperationFilter filter,
    int operationCount,
    BigDecimal totalIncome,
    BigDecimal totalExpense,
    Map<String, BigDecimal> incomeByCategory,
    Map<String, BigDecimal> expenseByCategory,
    List<BudgetStatus> budgets,
    List<String> unknownCategories) {

  public BigDecimal balance() {
    return totalIncome.subtract(totalExpense);
  }
}
