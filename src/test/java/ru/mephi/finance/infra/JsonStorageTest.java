package ru.mephi.finance.infra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.mephi.finance.core.exception.StorageException;
import ru.mephi.finance.core.model.OperationType;
import ru.mephi.finance.core.model.User;
import ru.mephi.finance.core.model.Wallet;

class JsonStorageTest {
  private final JsonWalletSnapshotFormat format = new JsonWalletSnapshotFormat();

  @TempDir Path directory;

  private static Wallet sampleWallet() {
    Wallet wallet = new Wallet("alice");
    wallet.addOperation(
        OperationType.INCOME,
        "Зарплата",
        new BigDecimal("20000"),
        LocalDateTime.of(2026, 11, 5, 9, 30),
        "аванс, \"первая\" часть");
    wallet.addOperation(
        OperationType.EXPENSE,
        "Еда",
        new BigDecimal("300.50"),
        LocalDateTime.of(2026, 11, 6, 13, 0),
        "");
    wallet.addCategory(OperationType.EXPENSE, "Коммунальные услуги");
    wallet.setBudget("Еда", new BigDecimal("4000"));
    return wallet;
  }

  @Test
  void walletSurvivesSaveAndLoad() {
    JsonFileWalletStorage storage = new JsonFileWalletStorage(directory, format);
    Wallet original = sampleWallet();

    storage.save(original);
    Wallet loaded = storage.load("alice").orElseThrow();

    assertEquals(original.operations(), loaded.operations());
    assertEquals(original.budgets(), loaded.budgets());
    assertEquals(
        original.categories(OperationType.EXPENSE), loaded.categories(OperationType.EXPENSE));
    assertEquals(original.balance(), loaded.balance());
    assertEquals(
        3,
        loaded
            .addOperation(OperationType.EXPENSE, "Еда", BigDecimal.ONE, LocalDateTime.now(), "")
            .id());
    assertTrue(Files.exists(storage.fileFor("alice")));
  }

  @Test
  void missingWalletFileMeansNoWallet() {
    assertEquals(Optional.empty(), new JsonFileWalletStorage(directory, format).load("nobody"));
  }

  @Test
  void corruptedWalletFileIsReportedClearly() throws IOException {
    JsonFileWalletStorage storage = new JsonFileWalletStorage(directory, format);
    Files.writeString(storage.fileFor("alice"), "{ это не json");

    StorageException error = assertThrows(StorageException.class, () -> storage.load("alice"));

    assertTrue(error.getMessage().contains("повреждён"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "[]",
        "{\"version\": 99}",
        "{\"operations\": [{\"id\": 1, \"type\": \"GIFT\", \"category\": \"x\","
            + " \"amount\": \"1\", \"dateTime\": \"2026-11-30T10:00:00\"}]}",
        "{\"operations\": [{\"id\": 1, \"type\": \"INCOME\", \"category\": \"x\","
            + " \"amount\": \"-1\", \"dateTime\": \"2026-11-30T10:00:00\"}]}",
        "{\"operations\": [{\"id\": 1, \"type\": \"INCOME\", \"category\": \"x\","
            + " \"amount\": \"1\", \"dateTime\": \"вчера\"}]}",
        "{\"operations\": [{\"id\": 1, \"type\": \"INCOME\", \"amount\": \"1\","
            + " \"dateTime\": \"2026-11-30T10:00:00\"}]}",
        "{\"budgets\": {\"Еда\": \"много\"}}"
      })
  void invalidSnapshotsAreRejected(String json) {
    assertThrows(StorageException.class, () -> format.read(new StringReader(json), "alice"));
  }

  @Test
  void usersSurviveRestart() {
    Path file = directory.resolve("nested").resolve("users.json");
    FileUserRepository repository = new FileUserRepository(file);
    repository.save(new User("alice", "hash-a", "salt-a"));
    repository.save(new User("bob", "hash-b", "salt-b"));

    FileUserRepository reloaded = new FileUserRepository(file);

    assertEquals(Optional.of(new User("bob", "hash-b", "salt-b")), reloaded.findByLogin("bob"));
    assertTrue(reloaded.exists("alice"));
    assertTrue(reloaded.findByLogin("carol").isEmpty());
  }

  @Test
  void corruptedUsersFileIsReported() throws IOException {
    Path file = directory.resolve("users.json");
    Files.writeString(file, "[{\"login\": \"alice\"}]");

    assertThrows(StorageException.class, () -> new FileUserRepository(file));
  }
}
