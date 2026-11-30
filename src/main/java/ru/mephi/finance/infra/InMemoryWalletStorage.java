package ru.mephi.finance.infra;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import ru.mephi.finance.core.model.Wallet;
import ru.mephi.finance.core.port.WalletStorage;

/** Отдаёт и принимает копии, как это делал бы файл: изменения без save сюда не попадают. */
public final class InMemoryWalletStorage implements WalletStorage {
  private final Map<String, Wallet> wallets = new HashMap<>();

  @Override
  public Optional<Wallet> load(String login) {
    return Optional.ofNullable(wallets.get(login)).map(Wallet::copy);
  }

  @Override
  public void save(Wallet wallet) {
    wallets.put(wallet.owner(), wallet.copy());
  }
}
