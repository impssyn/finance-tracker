package ru.mephi.finance.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.mephi.finance.core.model.Alert;
import ru.mephi.finance.core.model.OperationType;
import ru.mephi.finance.core.model.Wallet;

class AlertServiceTest {
  private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 30, 12, 0);

  private final AlertService alerts = new AlertService();
  private Wallet wallet;

  @BeforeEach
  void setUp() {
    wallet = new Wallet("alice");
    wallet.addOperation(OperationType.INCOME, "Зарплата", new BigDecimal("10000"), NOW, "");
    wallet.setBudget("Еда", new BigDecimal("1000"));
  }

  private void spend(String category, String amount) {
    wallet.addOperation(OperationType.EXPENSE, category, new BigDecimal(amount), NOW, "");
  }

  private List<Alert.Type> types(List<Alert> list) {
    return list.stream().map(Alert::type).toList();
  }

  @Test
  void noAlertsWhileBudgetIsFine() {
    spend("Еда", "799.99");

    assertTrue(alerts.checkAll(wallet).isEmpty());
  }

  @Test
  void warnsAtEightyPercentOfBudget() {
    spend("Еда", "800");

    List<Alert> result = alerts.checkAfterExpense(wallet, "Еда");

    assertEquals(List.of(Alert.Type.BUDGET_NEAR_LIMIT), types(result));
    assertTrue(result.get(0).message().contains("80.0%"));
  }

  @Test
  void reportsExhaustedBudget() {
    spend("Еда", "1000");

    assertEquals(
        List.of(Alert.Type.BUDGET_EXHAUSTED), types(alerts.checkAfterExpense(wallet, "Еда")));
  }

  @Test
  void reportsExceededBudgetWithOverrun() {
    spend("Еда", "1250");

    List<Alert> result = alerts.checkAfterExpense(wallet, "еда");

    assertEquals(List.of(Alert.Type.BUDGET_EXCEEDED), types(result));
    assertTrue(result.get(0).message().contains("250.00"));
    assertTrue(result.get(0).type().critical());
  }

  @Test
  void ignoresCategoriesWithoutBudget() {
    spend("Такси", "5000");

    assertTrue(alerts.checkAfterExpense(wallet, "Такси").isEmpty());
  }

  @Test
  void reportsExpensesExceedingIncome() {
    spend("Такси", "10000.01");

    assertEquals(List.of(Alert.Type.EXPENSES_EXCEED_INCOME), types(alerts.checkAll(wallet)));
  }

  @Test
  void reportsZeroBalance() {
    spend("Такси", "10000");

    assertEquals(List.of(Alert.Type.ZERO_BALANCE), types(alerts.checkAll(wallet)));
    assertTrue(alerts.checkAll(new Wallet("empty")).isEmpty());
  }

  @Test
  void checkAllCombinesBalanceAndBudgetAlerts() {
    wallet.setBudget("Такси", new BigDecimal("100"));
    spend("Еда", "900");
    spend("Такси", "20000");

    assertEquals(
        List.of(
            Alert.Type.EXPENSES_EXCEED_INCOME,
            Alert.Type.BUDGET_NEAR_LIMIT,
            Alert.Type.BUDGET_EXCEEDED),
        types(alerts.checkAll(wallet)));
  }
}
