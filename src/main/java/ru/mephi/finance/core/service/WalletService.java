package ru.mephi.finance.core.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import ru.mephi.finance.core.exception.NotFoundException;
import ru.mephi.finance.core.exception.ValidationException;
import ru.mephi.finance.core.model.Money;
import ru.mephi.finance.core.model.Operation;
import ru.mephi.finance.core.model.OperationType;
import ru.mephi.finance.core.model.TransferResult;
import ru.mephi.finance.core.model.Wallet;
import ru.mephi.finance.core.port.UserRepository;
import ru.mephi.finance.core.port.WalletStorage;

public final class WalletService {
  public static final String TRANSFER_CATEGORY = "Переводы";

  private final WalletStorage storage;
  private final UserRepository users;
  private final Clock clock;

  public WalletService(WalletStorage storage, UserRepository users, Clock clock) {
    this.storage = storage;
    this.users = users;
    this.clock = clock;
  }

  public Wallet open(String login) {
    return storage.load(login).orElseGet(() -> new Wallet(login));
  }

  public void save(Wallet wallet) {
    storage.save(wallet);
  }

  // Оба кошелька сохраняются сразу: кошелёк получателя в памяти не держится, только в файле.
  public TransferResult transfer(
      Wallet sender, String recipientLogin, BigDecimal amount, String description) {
    if (recipientLogin == null || recipientLogin.isBlank()) {
      throw new ValidationException("Не указан логин получателя");
    }
    String recipient = AuthService.normalizeLogin(recipientLogin);
    if (recipient.equals(sender.owner())) {
      throw new ValidationException("Нельзя перевести деньги самому себе");
    }
    if (!users.exists(recipient)) {
      throw new NotFoundException("Пользователь «" + recipient + "» не найден");
    }
    BigDecimal normalized = Money.normalize(amount);
    if (sender.balance().compareTo(normalized) < 0) {
      throw new ValidationException(
          "Недостаточно средств для перевода: баланс "
              + Money.format(sender.balance())
              + ", требуется "
              + Money.format(normalized));
    }

    String note = description == null || description.isBlank() ? "" : ": " + description.trim();
    LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    Wallet recipientWallet = open(recipient);
    Operation incoming =
        recipientWallet.addOperation(
            OperationType.INCOME,
            TRANSFER_CATEGORY,
            normalized,
            now,
            "Перевод от " + sender.owner() + note);
    Operation outgoing =
        sender.addOperation(
            OperationType.EXPENSE,
            TRANSFER_CATEGORY,
            normalized,
            now,
            "Перевод пользователю " + recipient + note);
    try {
      storage.save(sender);
      storage.save(recipientWallet);
    } catch (RuntimeException e) {
      // Получатель не получил деньги - отменяем списание и возвращаем файл отправителя назад.
      sender.removeOperation(outgoing.id());
      try {
        storage.save(sender);
      } catch (RuntimeException suppressed) {
        e.addSuppressed(suppressed);
      }
      throw e;
    }
    return new TransferResult(outgoing, incoming);
  }
}
