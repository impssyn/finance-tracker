package ru.mephi.finance.cli.command;

import java.util.List;
import java.util.Locale;
import ru.mephi.finance.cli.AppContext;
import ru.mephi.finance.cli.CommandRegistry;
import ru.mephi.finance.cli.CommandSpec;
import ru.mephi.finance.cli.CommandSpec.Access;
import ru.mephi.finance.cli.Console;
import ru.mephi.finance.cli.ParsedCommand;
import ru.mephi.finance.cli.TextTable;
import ru.mephi.finance.cli.UsageException;

public final class SystemCommands {
  private SystemCommands() {}

  public static void register(CommandRegistry registry) {
    registry.register(
        new CommandSpec(
            "help",
            Access.ANY,
            "Справка по командам",
            List.of("help [команда]"),
            List.of("Без аргумента - список всех команд, с аргументом - подробности и примеры."),
            List.of("help", "help stats"),
            (command, context) -> help(command, context, registry)));
    registry.register(
        new CommandSpec(
            "exit",
            Access.ANY,
            "Сохранить кошелёк и завершить работу",
            List.of("exit"),
            List.of("Если выполнен вход, кошелёк перед выходом сохраняется в файл."),
            List.of("exit"),
            (command, context) -> {
              command.allowOptions();
              CommandSupport.requireNoArgs(command.args());
              context.requestExit();
            }));
  }

  private static void help(ParsedCommand command, AppContext context, CommandRegistry registry) {
    command.allowOptions();
    Console console = context.console();
    if (command.args().isEmpty()) {
      TextTable table = new TextTable("Команда", "Описание", "Доступна");
      for (CommandSpec spec : registry.all()) {
        table.addRow(spec.name(), spec.description(), describe(spec.access()));
      }
      console.println(table.render());
      console.println("Формат и примеры: help <команда>, например: help expense");
      console.println(
          "Значения с пробелами берите в кавычки: category rename expense Еда \"Еда и кафе\"");
      return;
    }
    if (command.args().size() > 1) {
      throw new UsageException("Укажите одну команду");
    }
    String name = command.args().get(0).toLowerCase(Locale.ROOT);
    CommandSpec spec =
        registry
            .find(name)
            .orElseThrow(
                () ->
                    new UsageException("Неизвестная команда '" + name + "'. Список команд: help"));
    console.println(spec.name() + " - " + spec.description());
    console.println("Формат:");
    spec.usage().forEach(usage -> console.println("  " + usage));
    if (!spec.notes().isEmpty()) {
      console.println("Пояснения:");
      spec.notes().forEach(note -> console.println("  " + note));
    }
    console.println("Примеры:");
    spec.examples().forEach(example -> console.println("  " + example));
  }

  private static String describe(Access access) {
    return switch (access) {
      case ANY -> "всегда";
      case GUEST -> "до входа";
      case AUTHENTICATED -> "после входа";
    };
  }
}
