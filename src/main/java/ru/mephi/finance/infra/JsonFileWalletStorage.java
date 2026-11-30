package ru.mephi.finance.infra;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import ru.mephi.finance.core.exception.StorageException;
import ru.mephi.finance.core.model.Wallet;
import ru.mephi.finance.core.port.WalletSnapshotFormat;
import ru.mephi.finance.core.port.WalletStorage;

public final class JsonFileWalletStorage implements WalletStorage {
  private final Path directory;
  private final WalletSnapshotFormat format;

  public JsonFileWalletStorage(Path directory, WalletSnapshotFormat format) {
    this.directory = directory;
    this.format = format;
  }

  @Override
  public Optional<Wallet> load(String login) {
    Path file = fileFor(login);
    if (!Files.exists(file)) {
      return Optional.empty();
    }
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      return Optional.of(format.read(reader, login));
    } catch (IOException e) {
      throw new StorageException("Не удалось прочитать файл кошелька " + file, e);
    } catch (StorageException e) {
      throw new StorageException("Файл кошелька " + file + " повреждён. " + e.getMessage(), e);
    }
  }

  @Override
  public void save(Wallet wallet) {
    Path file = fileFor(wallet.owner());
    try {
      StringWriter buffer = new StringWriter();
      format.write(wallet, buffer);
      FileIo.writeAtomically(file, buffer.toString());
    } catch (IOException e) {
      throw new StorageException("Не удалось сохранить файл кошелька " + file, e);
    }
  }

  public Path fileFor(String login) {
    return directory.resolve(login + ".json");
  }
}
