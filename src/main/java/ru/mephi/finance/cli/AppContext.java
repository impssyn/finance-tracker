package ru.mephi.finance.cli;

import java.time.Clock;
import ru.mephi.finance.core.service.AlertService;
import ru.mephi.finance.core.service.AuthService;
import ru.mephi.finance.core.service.ExchangeService;
import ru.mephi.finance.core.service.StatisticsService;
import ru.mephi.finance.core.service.WalletService;

public final class AppContext {
  private final AuthService auth;
  private final WalletService wallets;
  private final StatisticsService statistics;
  private final AlertService alerts;
  private final ExchangeService exchange;
  private final Console console;
  private final Clock clock;
  private final Session session = new Session();
  private boolean exitRequested;

  public AppContext(
      AuthService auth,
      WalletService wallets,
      StatisticsService statistics,
      AlertService alerts,
      ExchangeService exchange,
      Console console,
      Clock clock) {
    this.auth = auth;
    this.wallets = wallets;
    this.statistics = statistics;
    this.alerts = alerts;
    this.exchange = exchange;
    this.console = console;
    this.clock = clock;
  }

  public AuthService auth() {
    return auth;
  }

  public WalletService wallets() {
    return wallets;
  }

  public StatisticsService statistics() {
    return statistics;
  }

  public AlertService alerts() {
    return alerts;
  }

  public ExchangeService exchange() {
    return exchange;
  }

  public Console console() {
    return console;
  }

  public Clock clock() {
    return clock;
  }

  public Session session() {
    return session;
  }

  public void requestExit() {
    exitRequested = true;
  }

  public boolean exitRequested() {
    return exitRequested;
  }
}
