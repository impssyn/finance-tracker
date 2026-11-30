package ru.mephi.finance.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.mephi.finance.core.exception.NotFoundException;
import ru.mephi.finance.core.exception.StorageException;
import ru.mephi.finance.core.exception.ValidationException;
import ru.mephi.finance.core.model.OperationType;
import ru.mephi.finance.core.model.TransferResult;
import ru.mephi.finance.core.model.User;
import ru.mephi.finance.core.model.Wallet;
import ru.mephi.finance.core.port.WalletStorage;
import ru.mephi.finance.infra.InMemoryUserRepository;
import ru.mephi.finance.infra.InMemoryWalletStorage;

class WalletServiceTest {
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

  private final InMemoryUserRepository users = new InMemoryUserRepository();
  private final InMemoryWalletStorage storage = new InMemoryWalletStorage();
  private final WalletService service = new WalletService(storage, users, CLOCK);
  private Wallet alice;

  @BeforeEach
  void setUp() {
    users.save(new User("alice", "hash", "salt"));
    users.save(new User("bob", "hash", "salt"));
    alice = service.open("alice");
    alice.addOperation(
        OperationType.INCOME, "Зарплата", new BigDecimal("1000"), LocalDateTime.now(CLOCK), "");
  }

  @Test
  void opensEmptyWalletForNewUserAndRestoresSavedOne() {
    assertTrue(service.open("bob").operations().isEmpty());

    service.save(alice);

    assertEquals(new BigDecimal("1000.00"), service.open("alice").balance());
  }

  @Test
  void transferRecordsExpenseForSenderAndIncomeForRecipient() {
    TransferResult result = service.transfer(alice, "Bob", new BigDecimal("250.50"), "за обед");

    assertEquals(OperationType.EXPENSE, result.outgoing().type());
    assertEquals(OperationType.INCOME, result.incoming().type());
    assertEquals(new BigDecimal("749.50"), alice.balance());
    assertTrue(result.outgoing().description().contains("bob"));
    assertTrue(result.incoming().description().contains("alice"));

    Wallet bob = service.open("bob");
    assertEquals(new BigDecimal("250.50"), bob.balance());
    assertEquals(new BigDecimal("749.50"), service.open("alice").balance());
  }

  @Test
  void transferValidatesRecipientAndAmount() {
    assertThrows(
        NotFoundException.class, () -> service.transfer(alice, "carol", BigDecimal.TEN, ""));
    assertThrows(
        ValidationException.class, () -> service.transfer(alice, "alice", BigDecimal.TEN, ""));
    assertThrows(
        ValidationException.class, () -> service.transfer(alice, "bob", BigDecimal.ZERO, ""));
    assertThrows(
        ValidationException.class,
        () -> service.transfer(alice, "bob", new BigDecimal("1000.01"), ""));
    assertThrows(ValidationException.class, () -> service.transfer(alice, " ", BigDecimal.TEN, ""));

    assertEquals(new BigDecimal("1000.00"), alice.balance());
    assertTrue(service.open("bob").operations().isEmpty());
  }

  @Test
  void transferIsRolledBackWhenRecipientCannotBeSaved() {
    WalletStorage failing =
        new WalletStorage() {
          @Override
          public Optional<Wallet> load(String login) {
            return storage.load(login);
          }

          @Override
          public void save(Wallet wallet) {
            if (wallet.owner().equals("bob")) {
              throw new StorageException("диск переполнен");
            }
            storage.save(wallet);
          }
        };
    WalletService unreliable = new WalletService(failing, users, CLOCK);

    assertThrows(
        StorageException.class, () -> unreliable.transfer(alice, "bob", BigDecimal.TEN, ""));

    assertEquals(new BigDecimal("1000.00"), alice.balance());
    assertEquals(new BigDecimal("1000.00"), storage.load("alice").orElseThrow().balance());
    assertTrue(storage.load("bob").isEmpty());
  }
}
