package ru.mephi.finance.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.mephi.finance.core.model.BudgetStatus;
import ru.mephi.finance.core.model.OperationFilter;
import ru.mephi.finance.core.model.OperationType;
import ru.mephi.finance.core.model.Summary;
import ru.mephi.finance.core.model.Wallet;

class StatisticsServiceTest {
  private final StatisticsService statistics = new StatisticsService();
  private Wallet wallet;

  // данные из примера в ТЗ
  @BeforeEach
  void setUp() {
    wallet = new Wallet("alice");
    add(OperationType.EXPENSE, "Еда", "300", 1);
    add(OperationType.EXPENSE, "Еда", "500", 5);
    add(OperationType.EXPENSE, "Развлечения", "3000", 10);
    add(OperationType.EXPENSE, "Коммунальные услуги", "3000", 15);
    add(OperationType.EXPENSE, "Такси", "1500", 20);
    add(OperationType.INCOME, "Зарплата", "20000", 5);
    add(OperationType.INCOME, "Зарплата", "40000", 20);
    add(OperationType.INCOME, "Бонус", "3000", 25);
    wallet.setBudget("Еда", new BigDecimal("4000"));
    wallet.setBudget("Развлечения", new BigDecimal("3000"));
    wallet.setBudget("Коммунальные услуги", new BigDecimal("2500"));
  }

  private void add(OperationType type, String category, String amount, int day) {
    wallet.addOperation(
        type, category, new BigDecimal(amount), LocalDateTime.of(2026, 11, day, 10, 0), "");
  }

  private static BigDecimal money(String value) {
    return new BigDecimal(value);
  }

  @Test
  void reproducesExampleFromSpecification() {
    Summary summary = statistics.summarize(wallet);

    assertEquals(money("63000.00"), summary.totalIncome());
    assertEquals(money("8300.00"), summary.totalExpense());
    assertEquals(money("54700.00"), summary.balance());
    assertEquals(
        Map.of("Зарплата", money("60000.00"), "Бонус", money("3000.00")),
        Map.copyOf(summary.incomeByCategory()));
    assertEquals(money("800.00"), summary.expenseByCategory().get("Еда"));
    assertEquals(money("1500.00"), summary.expenseByCategory().get("Такси"));

    Map<String, BigDecimal> remaining =
        Map.of(
            "Коммунальные услуги", money("-500.00"),
            "Еда", money("3200.00"),
            "Развлечения", money("0.00"));
    assertEquals(3, summary.budgets().size());
    for (BudgetStatus budget : summary.budgets()) {
      assertEquals(remaining.get(budget.category()), budget.remaining(), budget.category());
    }
    assertTrue(summary.unknownCategories().isEmpty());
  }

  @Test
  void countsSeveralSelectedCategoriesAndReportsUnknown() {
    Summary summary =
        statistics.summarize(wallet, OperationFilter.ofCategories(Set.of("еда", "Такси", "Кино")));

    assertEquals(money("2300.00"), summary.totalExpense());
    assertEquals(money("0.00"), summary.totalIncome());
    assertEquals(Set.of("Еда", "Такси"), summary.expenseByCategory().keySet());
    assertEquals(List.of("Кино"), summary.unknownCategories());
    assertEquals(1, summary.budgets().size());
    assertEquals("Еда", summary.budgets().get(0).category());
  }

  @Test
  void countsSingleCategory() {
    Summary summary =
        statistics.summarize(wallet, OperationFilter.ofCategories(Set.of("Зарплата")));

    assertEquals(money("60000.00"), summary.totalIncome());
    assertEquals(2, summary.operationCount());
  }

  @Test
  void filtersByPeriodInclusive() {
    Summary summary =
        statistics.summarize(
            wallet,
            OperationFilter.ofPeriod(LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 15)));

    assertEquals(money("20000.00"), summary.totalIncome());
    assertEquals(money("6500.00"), summary.totalExpense());
    assertEquals(4, summary.operationCount());
    assertEquals(money("0.00"), summary.expenseByCategory().get("Такси"));
  }

  @Test
  void emptySelectionGivesZeroTotals() {
    Summary summary =
        statistics.summarize(wallet, OperationFilter.ofPeriod(LocalDate.of(2030, 1, 1), null));

    assertEquals(0, summary.operationCount());
    assertEquals(0, summary.totalIncome().signum());
    assertEquals(0, summary.totalExpense().signum());
  }

  @Test
  void selectSortsChronologically() {
    List<Long> ids =
        statistics.select(wallet, OperationFilter.all()).stream().map(o -> o.id()).toList();

    assertEquals(List.of(1L, 2L, 6L, 3L, 4L, 5L, 7L, 8L), ids);
  }
}
