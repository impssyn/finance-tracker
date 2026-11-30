package ru.mephi.finance.cli.command;

import java.nio.file.Path;
import java.util.List;
import ru.mephi.finance.cli.AppContext;
import ru.mephi.finance.cli.CommandRegistry;
import ru.mephi.finance.cli.CommandSpec;
import ru.mephi.finance.cli.CommandSpec.Access;
import ru.mephi.finance.cli.Inputs;
import ru.mephi.finance.cli.ParsedCommand;
import ru.mephi.finance.cli.ReportRenderer;
import ru.mephi.finance.core.model.Summary;
import ru.mephi.finance.core.model.Wallet;

public final class ReportCommands {
  private ReportCommands() {}

  public static void register(CommandRegistry registry) {
    registry.register(
        new CommandSpec(
            "stats",
            Access.AUTHENTICATED,
            "Статистика: итоги, категории, бюджеты (на экран или в файл)",
            List.of(
                "stats [<категории через запятую>] [--categories <a,b>]"
                    + " [--from <дата>] [--to <дата>] [--out <файл>]"),
            List.of(
                "Без опций - отчёт по всем операциям.",
                "Категории перечисляются через запятую; о ненайденных выводится уведомление.",
                "--from и --to задают период (включительно), даты - ГГГГ-ММ-ДД или ДД.ММ.ГГГГ.",
                "--out сохраняет отчёт в текстовый файл вместо вывода на экран."),
            List.of(
                "stats",
                "stats Еда, Такси",
                "stats --categories \"Еда,Коммунальные услуги\" --from 2026-11-01",
                "stats --from 01.11.2026 --to 30.11.2026 --out report.txt"),
            ReportCommands::stats));
  }

  private static void stats(ParsedCommand command, AppContext context) {
    command.allowOptions("categories", "from", "to", "out");
    Wallet wallet = context.session().wallet();
    Summary summary = context.statistics().summarize(wallet, Inputs.filter(command));
    String report = ReportRenderer.summary(wallet.owner(), summary);
    if (command.option("out").isEmpty()) {
      context.console().println(report);
      return;
    }
    Path file = CommandSupport.filePath(command.option("out").get());
    context.exchange().writeText(file, report + System.lineSeparator());
    for (String unknown : summary.unknownCategories()) {
      context.console().println("Категория не найдена: " + unknown);
    }
    context.console().println("Отчёт сохранён в файл " + file.toAbsolutePath());
  }
}
