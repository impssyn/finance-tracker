package ru.mephi.finance.cli.command;

import java.util.List;
import java.util.Locale;
import ru.mephi.finance.cli.AppContext;
import ru.mephi.finance.cli.CommandRegistry;
import ru.mephi.finance.cli.CommandSpec;
import ru.mephi.finance.cli.CommandSpec.Access;
import ru.mephi.finance.cli.Inputs;
import ru.mephi.finance.cli.ParsedCommand;
import ru.mephi.finance.cli.TextTable;
import ru.mephi.finance.cli.UsageException;
import ru.mephi.finance.core.model.Money;
import ru.mephi.finance.core.model.OperationType;
import ru.mephi.finance.core.model.Wallet;

public final class CategoryCommands {
  private CategoryCommands() {}

  public static void register(CommandRegistry registry) {
    registry.register(
        new CommandSpec(
            "category",
            Access.AUTHENTICATED,
            "Категории: список, создание, переименование, удаление",
            List.of(
                "category list",
                "category add <income|expense> <название>",
                "category rename <income|expense> <старое название> <новое название>",
                "category remove <income|expense> <название>"),
            List.of(
                "Тип: income (доход) или expense (расход).",
                "В rename названия из нескольких слов берутся в кавычки.",
                "При переименовании операции и бюджет переносятся на новое название.",
                "Удалить можно только категорию без операций; её бюджет удаляется вместе с ней."),
            List.of(
                "category add expense Коммунальные услуги",
                "category rename expense Еда \"Продукты и кафе\"",
                "category remove expense Такси",
                "category list"),
            CategoryCommands::handle));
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
        list(wallet, context);
      }
      case "add" -> {
        requireTypeAndName(args);
        OperationType type = Inputs.parseType(args.get(0));
        String name = wallet.addCategory(type, joinFrom(args, 1));
        context
            .console()
            .println("Создана категория " + type.genitivePlural() + " «" + name + "».");
      }
      case "rename" -> {
        if (args.size() != 3) {
          throw new UsageException(
              "Нужны тип, старое и новое название (названия из нескольких слов - в кавычках)");
        }
        OperationType type = Inputs.parseType(args.get(0));
        String name = wallet.renameCategory(type, args.get(1), args.get(2));
        context
            .console()
            .println(
                "Категория " + type.genitivePlural() + " переименована: теперь «" + name + "».");
      }
      case "remove" -> {
        requireTypeAndName(args);
        OperationType type = Inputs.parseType(args.get(0));
        String name = wallet.removeCategory(type, joinFrom(args, 1));
        context
            .console()
            .println("Категория " + type.genitivePlural() + " «" + name + "» удалена.");
      }
      default ->
          throw new UsageException(
              "Неизвестное действие '" + action + "': ожидается list, add, rename или remove");
    }
  }

  private static void list(Wallet wallet, AppContext context) {
    TextTable table =
        new TextTable("Тип", "Категория", "Операций", "Сумма", "Бюджет").alignRight(2, 3, 4);
    for (OperationType type : OperationType.values()) {
      for (String category : wallet.categories(type)) {
        long count =
            wallet.operations().stream()
                .filter(operation -> operation.type() == type)
                .filter(operation -> operation.category().equals(category))
                .count();
        String budget =
            type == OperationType.EXPENSE
                ? wallet.budgetFor(category).map(Money::format).orElse("-")
                : "";
        table.addRow(
            type.title(),
            category,
            Long.toString(count),
            Money.format(wallet.total(type, category)),
            budget);
      }
    }
    context
        .console()
        .println(
            table.isEmpty()
                ? "Категорий пока нет. Создайте: category add expense Еда"
                : table.render());
  }

  private static void requireTypeAndName(List<String> args) {
    if (args.size() < 2) {
      throw new UsageException("Нужны тип (income или expense) и название категории");
    }
  }

  private static String joinFrom(List<String> args, int from) {
    return String.join(" ", args.subList(from, args.size()));
  }
}
