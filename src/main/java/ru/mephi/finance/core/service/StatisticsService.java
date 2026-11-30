package ru.mephi.finance.core.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import ru.mephi.finance.core.model.BudgetStatus;
import ru.mephi.finance.core.model.Money;
import ru.mephi.finance.core.model.Operation;
import ru.mephi.finance.core.model.OperationFilter;
import ru.mephi.finance.core.model.OperationType;
import ru.mephi.finance.core.model.Summary;
import ru.mephi.finance.core.model.Wallet;

public final class StatisticsService {
  private static final Comparator<Operation> CHRONOLOGICAL =
      Comparator.comparing(Operation::dateTime).thenComparingLong(Operation::id);

  public List<Operation> select(Wallet wallet, OperationFilter filter) {
    return wallet.operations().stream().filter(filter::matches).sorted(CHRONOLOGICAL).toList();
  }

  public Summary summarize(Wallet wallet) {
    return summarize(wallet, OperationFilter.all());
  }

  public Summary summarize(Wallet wallet, OperationFilter filter) {
    List<Operation> selected = select(wallet, filter);
    Map<String, BigDecimal> income = byCategory(wallet, selected, OperationType.INCOME, filter);
    Map<String, BigDecimal> expense = byCategory(wallet, selected, OperationType.EXPENSE, filter);

    List<BudgetStatus> budgets = new ArrayList<>();
    wallet
        .budgets()
        .forEach(
            (category, limit) -> {
              if (filter.acceptsCategory(category)) {
                budgets.add(
                    new BudgetStatus(category, limit, expense.getOrDefault(category, Money.ZERO)));
              }
            });

    List<String> unknown =
        filter.categoryList().stream().filter(name -> !wallet.hasCategory(name)).toList();

    return new Summary(
        filter,
        selected.size(),
        sum(income),
        sum(expense),
        income,
        expense,
        List.copyOf(budgets),
        unknown);
  }

  private static Map<String, BigDecimal> byCategory(
      Wallet wallet, List<Operation> selected, OperationType type, OperationFilter filter) {
    Map<String, BigDecimal> totals = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    for (String category : wallet.categories(type)) {
      if (filter.acceptsCategory(category)) {
        totals.put(category, Money.ZERO);
      }
    }
    for (Operation operation : selected) {
      if (operation.type() == type) {
        totals.merge(operation.category(), operation.amount(), BigDecimal::add);
      }
    }
    return totals;
  }

  private static BigDecimal sum(Map<String, BigDecimal> totals) {
    return totals.values().stream().reduce(Money.ZERO, BigDecimal::add);
  }
}
