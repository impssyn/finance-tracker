package ru.mephi.finance.core.service;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import ru.mephi.finance.core.exception.StorageException;
import ru.mephi.finance.core.model.Wallet;
import ru.mephi.finance.core.port.WalletSnapshotFormat;

public final class ExchangeService {
  private final WalletSnapshotFormat snapshotFormat;

  public ExchangeService(WalletSnapshotFormat snapshotFormat) {
    this.snapshotFormat = snapshotFormat;
  }

  public void exportSnapshot(Wallet wallet, Path file) {
    write(file, writer -> snapshotFormat.write(wallet, writer));
  }

  public int importSnapshot(Wallet wallet, Path file) {
    Wallet imported = read(file, reader -> snapshotFormat.read(reader, wallet.owner()));
    wallet.replaceWith(imported);
    return imported.operations().size();
  }

  public void writeText(Path file, String text) {
    write(file, writer -> writer.write(text));
  }

  private static void write(Path file, WriteAction action) {
    try {
      Path parent = file.toAbsolutePath().getParent();
      if (parent != null) {
        Files.createDirectories(parent);
      }
      try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
        action.accept(writer);
      }
    } catch (IOException e) {
      throw new StorageException("Не удалось записать файл " + file + ": " + reason(e), e);
    }
  }

  private static <T> T read(Path file, ReadAction<T> action) {
    if (Files.isDirectory(file)) {
      throw new StorageException("Не удалось прочитать файл " + file + ": это каталог");
    }
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      return action.apply(reader);
    } catch (NoSuchFileException e) {
      throw new StorageException("Файл не найден: " + file, e);
    } catch (IOException e) {
      throw new StorageException("Не удалось прочитать файл " + file + ": " + reason(e), e);
    }
  }

  private static String reason(IOException e) {
    return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
  }

  @FunctionalInterface
  private interface WriteAction {
    void accept(Writer writer) throws IOException;
  }

  @FunctionalInterface
  private interface ReadAction<T> {
    T apply(Reader reader) throws IOException;
  }
}
