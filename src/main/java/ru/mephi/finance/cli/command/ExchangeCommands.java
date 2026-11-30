package ru.mephi.finance.cli.command;

import java.nio.file.Path;
import java.util.List;
import ru.mephi.finance.cli.AppContext;
import ru.mephi.finance.cli.CommandRegistry;
import ru.mephi.finance.cli.CommandSpec;
import ru.mephi.finance.cli.CommandSpec.Access;
import ru.mephi.finance.cli.ParsedCommand;
import ru.mephi.finance.core.model.Wallet;

public final class ExchangeCommands {
  private ExchangeCommands() {}

  public static void register(CommandRegistry registry) {
    registry.register(
        new CommandSpec(
            "export",
            Access.AUTHENTICATED,
            "Сохранить снимок кошелька в JSON-файл",
            List.of("export <файл>"),
            List.of("В снимок попадают операции, категории и бюджеты."),
            List.of("export backup.json"),
            ExchangeCommands::exportSnapshot));
    registry.register(
        new CommandSpec(
            "import",
            Access.AUTHENTICATED,
            "Загрузить снимок кошелька из JSON-файла",
            List.of("import <файл>"),
            List.of(
                "Содержимое кошелька ЗАМЕНЯЕТСЯ снимком из файла.",
                "При ошибке в файле кошелёк не изменяется."),
            List.of("import backup.json"),
            ExchangeCommands::importSnapshot));
  }

  private static void exportSnapshot(ParsedCommand command, AppContext context) {
    command.allowOptions();
    Path file = CommandSupport.filePath(command.args());
    Wallet wallet = context.session().wallet();
    context.exchange().exportSnapshot(wallet, file);
    context
        .console()
        .println(
            "Снимок кошелька сохранён в файл "
                + file.toAbsolutePath()
                + " (операций: "
                + wallet.operations().size()
                + ").");
  }

  private static void importSnapshot(ParsedCommand command, AppContext context) {
    command.allowOptions();
    Path file = CommandSupport.filePath(command.args());
    Wallet wallet = context.session().wallet();
    int count = context.exchange().importSnapshot(wallet, file);
    context
        .console()
        .println("Кошелёк заменён снимком из файла. Операций в кошельке: " + count + ".");
    CommandSupport.printBalance(context);
    CommandSupport.printAlerts(context, context.alerts().checkAll(wallet));
  }
}
