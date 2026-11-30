package ru.mephi.finance.cli;

import ru.mephi.finance.cli.CommandSpec.Access;
import ru.mephi.finance.core.exception.FinanceException;
import ru.mephi.finance.core.model.Wallet;

public final class ConsoleApp {
  private final AppContext context;
  private final CommandRegistry registry;
  private final CommandParser parser = new CommandParser();

  public ConsoleApp(AppContext context, CommandRegistry registry) {
    this.context = context;
    this.registry = registry;
  }

  public void run() {
    Console console = context.console();
    console.println("Личные финансы. Введите help, чтобы увидеть список команд.");
    while (!context.exitRequested()) {
      String line = console.readLine(prompt());
      if (line == null) {
        console.println();
        break;
      }
      if (!line.isBlank()) {
        execute(line);
      }
    }
    saveSession();
    context.session().end();
    console.println("До свидания!");
  }

  void execute(String line) {
    Console console = context.console();
    CommandSpec spec = null;
    try {
      ParsedCommand command = parser.parse(line);
      spec = registry.find(command.name()).orElse(null);
      if (spec == null) {
        console.println(
            "Ошибка: неизвестная команда '"
                + command.name()
                + "'. Введите help, чтобы увидеть список команд.");
        return;
      }
      if (!checkAccess(spec)) {
        return;
      }
      spec.handler().handle(command, context);
    } catch (UsageException e) {
      console.println("Ошибка: " + e.getMessage());
      if (spec != null) {
        console.println("Формат:");
        spec.usage().forEach(usage -> console.println("  " + usage));
        console.println("Подробнее: help " + spec.name());
      }
    } catch (FinanceException e) {
      console.println("Ошибка: " + e.getMessage());
    } catch (RuntimeException e) {
      console.println("Непредвиденная ошибка: " + e);
    }
  }

  public void saveSession() {
    if (!context.session().isAuthenticated()) {
      return;
    }
    Wallet wallet = context.session().wallet();
    try {
      context.wallets().save(wallet);
      context.console().println("Кошелёк пользователя " + wallet.owner() + " сохранён.");
    } catch (FinanceException e) {
      context.console().println("Ошибка: " + e.getMessage());
    }
  }

  private boolean checkAccess(CommandSpec spec) {
    boolean authenticated = context.session().isAuthenticated();
    if (spec.access() == Access.AUTHENTICATED && !authenticated) {
      context
          .console()
          .println(
              "Ошибка: команда доступна после входа. Войдите: login <логин> <пароль>"
                  + " или зарегистрируйтесь: register <логин> <пароль>");
      return false;
    }
    if (spec.access() == Access.GUEST && authenticated) {
      context
          .console()
          .println(
              "Ошибка: вы уже вошли как "
                  + context.session().user().login()
                  + ". Сначала выполните logout.");
      return false;
    }
    return true;
  }

  private String prompt() {
    return context.session().isAuthenticated() ? context.session().user().login() + "> " : "> ";
  }
}
