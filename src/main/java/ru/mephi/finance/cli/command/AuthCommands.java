package ru.mephi.finance.cli.command;

import java.util.List;
import ru.mephi.finance.cli.AppContext;
import ru.mephi.finance.cli.CommandRegistry;
import ru.mephi.finance.cli.CommandSpec;
import ru.mephi.finance.cli.CommandSpec.Access;
import ru.mephi.finance.cli.ParsedCommand;
import ru.mephi.finance.cli.UsageException;
import ru.mephi.finance.core.exception.FinanceException;
import ru.mephi.finance.core.model.User;
import ru.mephi.finance.core.model.Wallet;

public final class AuthCommands {
  private AuthCommands() {}

  public static void register(CommandRegistry registry) {
    registry.register(
        new CommandSpec(
            "register",
            Access.GUEST,
            "Зарегистрировать пользователя и войти",
            List.of("register <логин> <пароль>"),
            List.of(
                "Логин: 3-32 символа - латинские буквы, цифры, «_», «.», «-»; регистр не важен.",
                "Пароль: 4-64 символа без пробелов."),
            List.of("register alice secret1"),
            AuthCommands::registerUser));
    registry.register(
        new CommandSpec(
            "login",
            Access.GUEST,
            "Войти по логину и паролю",
            List.of("login <логин> <пароль>"),
            List.of("При входе кошелёк загружается из файла."),
            List.of("login alice secret1"),
            AuthCommands::login));
    registry.register(
        new CommandSpec(
            "logout",
            Access.AUTHENTICATED,
            "Сохранить кошелёк и выйти из учётной записи",
            List.of("logout"),
            List.of("После выхода можно войти под другим пользователем."),
            List.of("logout"),
            AuthCommands::logout));
  }

  private static void registerUser(ParsedCommand command, AppContext context) {
    command.allowOptions();
    Credentials credentials = credentials(command);
    User user = context.auth().register(credentials.login(), credentials.password());
    context.console().println("Пользователь " + user.login() + " зарегистрирован.");
    open(user, context);
  }

  private static void login(ParsedCommand command, AppContext context) {
    command.allowOptions();
    Credentials credentials = credentials(command);
    User user = context.auth().authenticate(credentials.login(), credentials.password());
    open(user, context);
  }

  private static void logout(ParsedCommand command, AppContext context) {
    command.allowOptions();
    CommandSupport.requireNoArgs(command.args());
    Wallet wallet = context.session().wallet();
    context.wallets().save(wallet);
    context.session().end();
    context
        .console()
        .println("Кошелёк сохранён. Вы вышли из учётной записи " + wallet.owner() + ".");
  }

  private static void open(User user, AppContext context) {
    Wallet wallet;
    try {
      wallet = context.wallets().open(user.login());
    } catch (FinanceException e) {
      throw new FinanceException("Вход не выполнен. " + e.getMessage(), e);
    }
    context.session().start(user, wallet);
    context
        .console()
        .println(
            "Вы вошли как "
                + user.login()
                + ". Операций в кошельке: "
                + wallet.operations().size()
                + ".");
    CommandSupport.printBalance(context);
    CommandSupport.printAlerts(context, context.alerts().checkAll(wallet));
  }

  private static Credentials credentials(ParsedCommand command) {
    List<String> args = command.args();
    if (args.size() != 2) {
      throw new UsageException("Нужны логин и пароль (без пробелов)");
    }
    return new Credentials(args.get(0), args.get(1));
  }

  private record Credentials(String login, String password) {}
}
