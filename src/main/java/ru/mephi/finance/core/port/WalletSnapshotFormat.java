package ru.mephi.finance.core.port;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import ru.mephi.finance.core.model.Wallet;

public interface WalletSnapshotFormat {
  void write(Wallet wallet, Writer writer) throws IOException;

  Wallet read(Reader reader, String owner) throws IOException;
}
