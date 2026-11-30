package ru.mephi.finance.cli.command;

import java.math.BigDecimal;
import java.util.List;
import ru.mephi.finance.cli.AppContext;
import ru.mephi.finance.cli.CommandRegistry;
import ru.mephi.finance.cli.CommandSpec;
import ru.mephi.finance.cli.CommandSpec.Access;
import ru.mephi.finance.cli.ParsedCommand;
import ru.mephi.finance.cli.ReportRenderer;
import ru.mephi.finance.cli.UsageException;
import ru.mephi.finance.core.model.Money;
import ru.mephi.finance.core.model.TransferResult;
import ru.mephi.finance.core.model.Wallet;
import ru.mephi.finance.core.service.WalletService;

public final class TransferCommands {
  private TransferCommands() {}

  public static void register(CommandRegistry registry) {
    registry.register(
        new CommandSpec(
            "transfer",
            Access.AUTHENTICATED,
            "Перевести деньги другому пользователю",
            List.of("transfer <логин получателя> <сумма> [комментарий]"),
            List.of(
                "У отправителя фиксируется расход, у получателя - доход в категории «"
                    + WalletService.TRANSFER_CATEGORY
                    + "».",
                "Перевести можно не больше текущего баланса.",
                "Оба кошелька сохраняются в файлы сразу после перевода."),
            List.of("transfer bob 1500", "transfer bob 250.50 за обед"),
            TransferCommands::transfer));
  }

  private static void transfer(ParsedCommand command, AppContext context) {
    command.allowOptions();
    List<String> args = command.args();
    if (args.size() < 2) {
      throw new UsageException("Нужны логин получателя и сумма");
    }
    BigDecimal amount = Money.parse(args.get(1));
    String comment = String.join(" ", args.subList(2, args.size()));
    Wallet wallet = context.session().wallet();

    TransferResult result = context.wallets().transfer(wallet, args.get(0), amount, comment);

    context
        .console()
        .println("Перевод выполнен. " + ReportRenderer.operationLine(result.outgoing()));
    CommandSupport.printBalance(context);
    CommandSupport.printAlerts(
        context, context.alerts().checkAfterExpense(wallet, result.outgoing().category()));
  }
}
