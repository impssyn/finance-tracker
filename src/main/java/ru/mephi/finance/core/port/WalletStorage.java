package ru.mephi.finance.core.port;

import java.util.Optional;
import ru.mephi.finance.core.model.Wallet;

public interface WalletStorage {
  Optional<Wallet> load(String login);

  void save(Wallet wallet);
}
