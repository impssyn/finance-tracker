package ru.mephi.finance.cli.command;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import ru.mephi.finance.cli.AppContext;
import ru.mephi.finance.cli.CommandRegistry;
import ru.mephi.finance.cli.CommandSpec;
import ru.mephi.finance.cli.CommandSpec.Access;
import ru.mephi.finance.cli.Inputs;
import ru.mephi.finance.cli.ParsedCommand;
import ru.mephi.finance.cli.ReportRenderer;
import ru.mephi.finance.core.model.Money;
import ru.mephi.finance.core.model.Operation;
import ru.mephi.finance.core.model.OperationFilter;
import ru.mephi.finance.core.model.OperationType;
import ru.mephi.finance.core.model.Wallet;

public final class OperationCommands {
  private static final List<String> ADD_NOTES =
      List.of(
          "Если категории ещё нет, она будет создана.",
          "Название категории из нескольких слов можно писать без кавычек: сумма - первое число.",
          "Если в названии есть число, возьмите название в кавычки.",
          "--date - дата операции (ГГГГ-ММ-ДД или ДД.ММ.ГГГГ), по умолчанию - сейчас.");

  private OperationCommands() {}

  public static void register(CommandRegistry registry) {
    registry.register(
        new CommandSpec(
            "income",
            Access.AUTHENTICATED,
            "Добавить доход",
            List.of("income <категория> <сумма> [описание] [--date <дата>]"),
            ADD_NOTES,
            List.of("income Зарплата 20000", "income Бонус 3000 годовая премия --date 2026-11-15"),
            (command, context) -> add(OperationType.INCOME, command, context)));
    registry.register(
        new CommandSpec(
            "expense",
            Access.AUTHENTICATED,
            "Добавить расход",
            List.of("expense <категория> <сумма> [описание] [--date <дата>]"),
            ADD_NOTES,
            List.of(
                "expense Еда 300",
                "expense Коммунальные услуги 3000 за ноябрь",
                "expense \"Такси 24\" 1500.50 --date 28.11.2026"),
            (command, context) -> add(OperationType.EXPENSE, command, context)));
    registry.register(
        new CommandSpec(
            "operations",
            Access.AUTHENTICATED,
            "Показать операции (с фильтрами)",
            List.of("operations [--categories <a,b>] [--from <дата>] [--to <дата>]"),
            List.of(
                "Без опций выводятся все операции в хронологическом порядке.",
                "Границы периода включаются в выборку."),
            List.of(
                "operations",
                "operations --from 2026-11-01 --to 2026-11-30",
                "operations --categories \"Еда,Такси\""),
            OperationCommands::list));
  }

  private static void add(OperationType type, ParsedCommand command, AppContext context) {
    command.allowOptions("date");
    Inputs.AmountSplit split = Inputs.splitAtAmount(command.args());
    BigDecimal amount = Money.parse(split.amount());
    LocalDateTime dateTime = Inputs.operationDateTime(command, context.clock());
    Wallet wallet = context.session().wallet();
    boolean newCategory = !wallet.hasCategory(type, split.category());

    Operation operation =
        wallet.addOperation(type, split.category(), amount, dateTime, split.description());

    if (newCategory) {
      context
          .console()
          .println(
              "Создана категория " + type.genitivePlural() + " «" + operation.category() + "».");
    }
    context.console().println("Добавлено " + ReportRenderer.operationLine(operation));
    CommandSupport.printBalance(context);
    if (type == OperationType.EXPENSE) {
      CommandSupport.printAlerts(
          context, context.alerts().checkAfterExpense(wallet, operation.category()));
    }
  }

  private static void list(ParsedCommand command, AppContext context) {
    command.allowOptions("categories", "from", "to");
    CommandSupport.requireNoArgs(command.args());
    OperationFilter filter = Inputs.filter(command);
    Wallet wallet = context.session().wallet();
    for (String category : filter.categoryList()) {
      if (!wallet.hasCategory(category)) {
        context.console().println("Категория не найдена: " + category);
      }
    }
    context
        .console()
        .println(ReportRenderer.operations(context.statistics().select(wallet, filter)));
  }
}
