package ru.mephi.finance.cli;

import ru.mephi.finance.core.model.User;
import ru.mephi.finance.core.model.Wallet;

public final class Session {
  private User user;
  private Wallet wallet;

  public boolean isAuthenticated() {
    return user != null;
  }

  public void start(User authenticatedUser, Wallet userWallet) {
    this.user = authenticatedUser;
    this.wallet = userWallet;
  }

  public void end() {
    this.user = null;
    this.wallet = null;
  }

  public User user() {
    requireAuthenticated();
    return user;
  }

  public Wallet wallet() {
    requireAuthenticated();
    return wallet;
  }

  private void requireAuthenticated() {
    if (user == null) {
      throw new IllegalStateException("Пользователь не авторизован");
    }
  }
}
