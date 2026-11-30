package ru.mephi.finance;

import java.io.BufferedReader;
import java.io.PrintStream;
import java.nio.file.Path;
import java.time.Clock;
import ru.mephi.finance.cli.AppContext;
import ru.mephi.finance.cli.CommandRegistry;
import ru.mephi.finance.cli.Console;
import ru.mephi.finance.cli.ConsoleApp;
import ru.mephi.finance.cli.command.AuthCommands;
import ru.mephi.finance.cli.command.BudgetCommands;
import ru.mephi.finance.cli.command.CategoryCommands;
import ru.mephi.finance.cli.command.ExchangeCommands;
import ru.mephi.finance.cli.command.OperationCommands;
import ru.mephi.finance.cli.command.ReportCommands;
import ru.mephi.finance.cli.command.SystemCommands;
import ru.mephi.finance.cli.command.TransferCommands;
import ru.mephi.finance.core.port.UserRepository;
import ru.mephi.finance.core.port.WalletSnapshotFormat;
import ru.mephi.finance.core.port.WalletStorage;
import ru.mephi.finance.core.service.AlertService;
import ru.mephi.finance.core.service.AuthService;
import ru.mephi.finance.core.service.ExchangeService;
import ru.mephi.finance.core.service.StatisticsService;
import ru.mephi.finance.core.service.WalletService;
import ru.mephi.finance.infra.FileUserRepository;
import ru.mephi.finance.infra.JsonFileWalletStorage;
import ru.mephi.finance.infra.JsonWalletSnapshotFormat;
import ru.mephi.finance.infra.Pbkdf2PasswordHasher;

public final class ApplicationFactory {
  private ApplicationFactory() {}

  public static ConsoleApp create(
      Path dataDirectory, BufferedReader in, PrintStream out, Clock clock) {
    WalletSnapshotFormat snapshotFormat = new JsonWalletSnapshotFormat();
    UserRepository users = new FileUserRepository(dataDirectory.resolve("users.json"));
    WalletStorage storage =
        new JsonFileWalletStorage(dataDirectory.resolve("wallets"), snapshotFormat);

    AppContext context =
        new AppContext(
            new AuthService(users, new Pbkdf2PasswordHasher()),
            new WalletService(storage, users, clock),
            new StatisticsService(),
            new AlertService(),
            new ExchangeService(snapshotFormat),
            new Console(in, out),
            clock);
    return new ConsoleApp(context, commands());
  }

  private static CommandRegistry commands() {
    CommandRegistry registry = new CommandRegistry();
    SystemCommands.register(registry);
    AuthCommands.register(registry);
    OperationCommands.register(registry);
    CategoryCommands.register(registry);
    BudgetCommands.register(registry);
    ReportCommands.register(registry);
    TransferCommands.register(registry);
    ExchangeCommands.register(registry);
    return registry;
  }
}
