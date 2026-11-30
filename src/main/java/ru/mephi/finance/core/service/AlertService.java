package ru.mephi.finance.core.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ru.mephi.finance.core.model.Alert;
import ru.mephi.finance.core.model.BudgetStatus;
import ru.mephi.finance.core.model.Money;
import ru.mephi.finance.core.model.OperationType;
import ru.mephi.finance.core.model.Wallet;

public final class AlertService {
  public static final int NEAR_LIMIT_PERCENT = 80;

  public List<Alert> checkAll(Wallet wallet) {
    List<Alert> alerts = new ArrayList<>();
    checkBalance(wallet).ifPresent(alerts::add);
    for (String category : wallet.budgets().keySet()) {
      checkBudget(wallet, category).ifPresent(alerts::add);
    }
    return alerts;
  }

  public List<Alert> checkAfterExpense(Wallet wallet, String category) {
    List<Alert> alerts = new ArrayList<>();
    checkBudget(wallet, category).ifPresent(alerts::add);
    checkBalance(wallet).ifPresent(alerts::add);
    return alerts;
  }

  public Optional<Alert> checkBudget(Wallet wallet, String category) {
    Optional<BigDecimal> limit = wallet.budgetFor(category);
    if (limit.isEmpty()) {
      return Optional.empty();
    }
    String name = wallet.findCategory(OperationType.EXPENSE, category).orElse(category);
    BudgetStatus status =
        new BudgetStatus(name, limit.get(), wallet.total(OperationType.EXPENSE, name));
    String spentOfLimit = Money.format(status.spent()) + " из " + Money.format(status.limit());
    if (status.isExceeded()) {
      return Optional.of(
          new Alert(
              Alert.Type.BUDGET_EXCEEDED,
              "Превышен бюджет по категории «"
                  + name
                  + "»: потрачено "
                  + spentOfLimit
                  + ", перерасход "
                  + Money.format(status.remaining().negate())));
    }
    if (status.isExhausted()) {
      return Optional.of(
          new Alert(
              Alert.Type.BUDGET_EXHAUSTED,
              "Бюджет по категории «" + name + "» израсходован полностью: " + spentOfLimit));
    }
    if (status.isNearLimit(NEAR_LIMIT_PERCENT)) {
      return Optional.of(
          new Alert(
              Alert.Type.BUDGET_NEAR_LIMIT,
              "Израсходовано "
                  + status.usagePercent()
                  + "% бюджета по категории «"
                  + name
                  + "»: "
                  + spentOfLimit
                  + ", осталось "
                  + Money.format(status.remaining())));
    }
    return Optional.empty();
  }

  public Optional<Alert> checkBalance(Wallet wallet) {
    BigDecimal income = wallet.totalIncome();
    BigDecimal expense = wallet.totalExpense();
    if (expense.compareTo(income) > 0) {
      return Optional.of(
          new Alert(
              Alert.Type.EXPENSES_EXCEED_INCOME,
              "Расходы ("
                  + Money.format(expense)
                  + ") превысили доходы ("
                  + Money.format(income)
                  + ") на "
                  + Money.format(expense.subtract(income))));
    }
    if (!wallet.operations().isEmpty() && expense.compareTo(income) == 0) {
      return Optional.of(
          new Alert(Alert.Type.ZERO_BALANCE, "Баланс кошелька равен нулю: все доходы потрачены"));
    }
    return Optional.empty();
  }
}
