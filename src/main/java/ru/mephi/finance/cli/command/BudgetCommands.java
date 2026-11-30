package ru.mephi.finance.cli.command;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import ru.mephi.finance.cli.AppContext;
import ru.mephi.finance.cli.CommandRegistry;
import ru.mephi.finance.cli.CommandSpec;
import ru.mephi.finance.cli.CommandSpec.Access;
import ru.mephi.finance.cli.ParsedCommand;
import ru.mephi.finance.cli.ReportRenderer;
import ru.mephi.finance.cli.UsageException;
import ru.mephi.finance.core.model.Money;
import ru.mephi.finance.core.model.OperationType;
import ru.mephi.finance.core.model.Wallet;

public final class BudgetCommands {
  private BudgetCommands() {}

  public static void register(CommandRegistry registry) {
    registry.register(
        new CommandSpec(
            "budget",
            Access.AUTHENTICATED,
            "Бюджеты: список, установка, изменение, удаление",
            List.of(
                "budget list",
                "budget set <категория расходов> <сумма>",
                "budget remove <категория расходов>"),
            List.of(
                "set устанавливает бюджет или изменяет уже установленный.",
                "Если категории расходов ещё нет, она будет создана.",
                "Бюджет сравнивается со всеми расходами по категории."),
            List.of("budget set Еда 4000", "budget set Коммунальные услуги 2500", "budget list"),
            BudgetCommands::handle));
  }

  private static void handle(ParsedCommand command, AppContext context) {
    command.allowOptions();
    String action =
        command.args().isEmpty() ? "list" : command.args().get(0).toLowerCase(Locale.ROOT);
    List<String> args = command.args().isEmpty() ? List.of() : command.shift().args();
    Wallet wallet = context.session().wallet();
    switch (action) {
      case "list" -> {
        CommandSupport.requireNoArgs(args);
        context
            .console()
            .println(ReportRenderer.budgets(context.statistics().summarize(wallet).budgets()));
      }
      case "set" -> set(args, wallet, context);
      case "remove" -> {
        if (args.isEmpty()) {
          throw new UsageException("Не указана категория");
        }
        String category = String.join(" ", args);
        BigDecimal removed = wallet.removeBudget(category);
        String name = wallet.findCategory(OperationType.EXPENSE, category).orElse(category);
        context
            .console()
            .println("Бюджет " + Money.format(removed) + " по категории «" + name + "» удалён.");
      }
      default ->
          throw new UsageException(
              "Неизвестное действие '" + action + "': ожидается list, set или remove");
    }
  }

  private static void set(List<String> args, Wallet wallet, AppContext context) {
    if (args.size() < 2) {
      throw new UsageException("Нужны категория и сумма бюджета");
    }
    String rawAmount = args.get(args.size() - 1);
    if (!Money.looksLikeAmount(rawAmount)) {
      throw new UsageException(
          "Некорректная сумма бюджета '" + rawAmount + "': ожидается число последним аргументом");
    }
    BigDecimal limit = Money.parse(rawAmount);
    String category = String.join(" ", args.subList(0, args.size() - 1));
    boolean newCategory = !wallet.hasCategory(OperationType.EXPENSE, category);

    Optional<BigDecimal> previous = wallet.setBudget(category, limit);

    String name = wallet.findCategory(OperationType.EXPENSE, category).orElse(category);
    if (newCategory) {
      context.console().println("Создана категория расходов «" + name + "».");
    }
    context
        .console()
        .println(
            previous
                .map(
                    old ->
                        "Бюджет по категории «"
                            + name
                            + "» изменён: "
                            + Money.format(old)
                            + " -> "
                            + Money.format(limit))
                .orElse("Бюджет по категории «" + name + "» установлен: " + Money.format(limit)));
    BigDecimal spent = wallet.total(OperationType.EXPENSE, name);
    context
        .console()
        .println(
            "Потрачено: "
                + Money.format(spent)
                + ", оставшийся бюджет: "
                + Money.format(limit.subtract(spent)));
    context
        .alerts()
        .checkBudget(wallet, name)
        .ifPresent(alert -> CommandSupport.printAlerts(context, List.of(alert)));
  }
}
