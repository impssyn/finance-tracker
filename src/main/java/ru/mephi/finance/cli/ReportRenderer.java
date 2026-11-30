package ru.mephi.finance.cli;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import ru.mephi.finance.core.model.Alert;
import ru.mephi.finance.core.model.BudgetStatus;
import ru.mephi.finance.core.model.Money;
import ru.mephi.finance.core.model.Operation;
import ru.mephi.finance.core.model.OperationFilter;
import ru.mephi.finance.core.model.OperationType;
import ru.mephi.finance.core.model.Summary;
import ru.mephi.finance.core.service.AlertService;

public final class ReportRenderer {
  private static final DateTimeFormatter DATE_TIME =
      DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

  private ReportRenderer() {}

  public static String summary(String owner, Summary summary) {
    StringBuilder report = new StringBuilder();
    report.append("Отчёт по кошельку пользователя ").append(owner).append('\n');
    report.append(describeFilter(summary.filter())).append('\n');
    for (String unknown : summary.unknownCategories()) {
      report.append("Категория не найдена: ").append(unknown).append('\n');
    }
    if (summary.operationCount() == 0) {
      report.append("Нет операций, соответствующих условиям выборки.\n");
    }
    report.append('\n');
    report.append("Общий доход: ").append(Money.format(summary.totalIncome())).append('\n');
    report.append("Общие расходы: ").append(Money.format(summary.totalExpense())).append('\n');
    report.append("Баланс: ").append(Money.format(summary.balance())).append('\n');
    report.append('\n').append("Доходы по категориям:").append('\n');
    report.append(amountsTable(summary.incomeByCategory())).append('\n');
    report.append('\n').append("Расходы по категориям:").append('\n');
    report.append(amountsTable(summary.expenseByCategory())).append('\n');
    report.append('\n').append("Бюджет по категориям:").append('\n');
    report.append(budgets(summary.budgets()));
    return report.toString();
  }

  public static String budgets(List<BudgetStatus> budgets) {
    if (budgets.isEmpty()) {
      return "  (бюджеты не установлены)";
    }
    TextTable table =
        new TextTable(
                "Категория", "Бюджет", "Потрачено", "Оставшийся бюджет", "Использовано", "Статус")
            .alignRight(1, 2, 3, 4);
    for (BudgetStatus budget : budgets) {
      table.addRow(
          budget.category(),
          Money.format(budget.limit()),
          Money.format(budget.spent()),
          Money.format(budget.remaining()),
          budget.usagePercent() + "%",
          budgetState(budget));
    }
    return table.render();
  }

  public static String operations(List<Operation> operations) {
    if (operations.isEmpty()) {
      return "Операций не найдено.";
    }
    TextTable table =
        new TextTable("#", "Дата", "Тип", "Категория", "Сумма", "Описание").alignRight(0, 4);
    BigDecimal income = Money.ZERO;
    BigDecimal expense = Money.ZERO;
    for (Operation operation : operations) {
      boolean isIncome = operation.type() == OperationType.INCOME;
      table.addRow(
          Long.toString(operation.id()),
          DATE_TIME.format(operation.dateTime()),
          operation.type().title(),
          operation.category(),
          (isIncome ? "+" : "-") + Money.format(operation.amount()),
          operation.description());
      if (isIncome) {
        income = income.add(operation.amount());
      } else {
        expense = expense.add(operation.amount());
      }
    }
    return table.render()
        + "\nОпераций: "
        + operations.size()
        + " | доходы: "
        + Money.format(income)
        + " | расходы: "
        + Money.format(expense);
  }

  public static String operationLine(Operation operation) {
    String line =
        "#"
            + operation.id()
            + ": "
            + operation.type().title()
            + ", «"
            + operation.category()
            + "», "
            + Money.format(operation.amount())
            + " ("
            + DATE_TIME.format(operation.dateTime())
            + ")";
    return operation.description().isEmpty() ? line : line + " - " + operation.description();
  }

  public static String alerts(List<Alert> alerts) {
    StringBuilder text = new StringBuilder();
    for (Alert alert : alerts) {
      if (text.length() > 0) {
        text.append('\n');
      }
      text.append(alert.type().critical() ? "[!] ВНИМАНИЕ: " : "[i] Предупреждение: ")
          .append(alert.message());
    }
    return text.toString();
  }

  private static String amountsTable(Map<String, BigDecimal> amounts) {
    if (amounts.isEmpty()) {
      return "  (нет данных)";
    }
    TextTable table = new TextTable("Категория", "Сумма").alignRight(1);
    amounts.forEach((category, amount) -> table.addRow(category, Money.format(amount)));
    return table.render();
  }

  private static String budgetState(BudgetStatus budget) {
    if (budget.isExceeded()) {
      return "превышен";
    }
    if (budget.isExhausted()) {
      return "исчерпан";
    }
    if (budget.isNearLimit(AlertService.NEAR_LIMIT_PERCENT)) {
      return "близко к лимиту";
    }
    return "в норме";
  }

  private static String describeFilter(OperationFilter filter) {
    String period;
    if (filter.from() != null && filter.to() != null) {
      period = "с " + filter.from() + " по " + filter.to();
    } else if (filter.from() != null) {
      period = "с " + filter.from();
    } else if (filter.to() != null) {
      period = "по " + filter.to();
    } else {
      period = "всё время";
    }
    String categories = filter.hasCategories() ? String.join(", ", filter.categoryList()) : "все";
    return "Период: " + period + " | Категории: " + categories;
  }
}
