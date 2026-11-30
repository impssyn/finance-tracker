package ru.mephi.finance.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.mephi.finance.core.exception.ConflictException;
import ru.mephi.finance.core.exception.NotFoundException;
import ru.mephi.finance.core.exception.ValidationException;

class WalletTest {
  private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 30, 12, 0);

  private Wallet wallet;

  @BeforeEach
  void setUp() {
    wallet = new Wallet("alice");
  }

  private Operation expense(String category, String amount) {
    return wallet.addOperation(OperationType.EXPENSE, category, new BigDecimal(amount), NOW, null);
  }

  private Operation income(String category, String amount) {
    return wallet.addOperation(OperationType.INCOME, category, new BigDecimal(amount), NOW, null);
  }

  @Test
  void newWalletIsEmpty() {
    assertEquals("alice", wallet.owner());
    assertTrue(wallet.operations().isEmpty());
    assertEquals(0, wallet.balance().signum());
  }

  @Test
  void tracksOperationsAndBalance() {
    income("Зарплата", "20000");
    expense("Еда", "300");
    expense("Еда", "500.50");

    assertEquals(3, wallet.operations().size());
    assertEquals(new BigDecimal("20000.00"), wallet.totalIncome());
    assertEquals(new BigDecimal("800.50"), wallet.totalExpense());
    assertEquals(new BigDecimal("19199.50"), wallet.balance());
    assertEquals(new BigDecimal("800.50"), wallet.total(OperationType.EXPENSE, "еда"));
  }

  @Test
  void assignsSequentialIdsAndCreatesCategories() {
    Operation first = expense("Еда", "1");
    Operation second = income("Зарплата", "2");

    assertEquals(1, first.id());
    assertEquals(2, second.id());
    assertTrue(wallet.hasCategory(OperationType.EXPENSE, "Еда"));
    assertTrue(wallet.hasCategory(OperationType.INCOME, "Зарплата"));
    assertFalse(wallet.hasCategory(OperationType.INCOME, "Еда"));
  }

  @Test
  void categoryNamesAreCaseInsensitiveAndKeepOriginalSpelling() {
    expense("Еда", "100");
    Operation second = expense("  ЕДА ", "50");

    assertEquals("Еда", second.category());
    assertEquals(List.of("Еда"), List.copyOf(wallet.categories(OperationType.EXPENSE)));
  }

  @Test
  void rejectsInvalidOperationsWithoutSideEffects() {
    assertThrows(ValidationException.class, () -> expense("Еда", "0"));
    assertThrows(ValidationException.class, () -> expense("Еда", "-10"));
    assertThrows(ValidationException.class, () -> expense("  ", "10"));
    assertThrows(ValidationException.class, () -> expense("a,b", "10"));
    assertThrows(ValidationException.class, () -> expense("x".repeat(51), "10"));

    assertTrue(wallet.operations().isEmpty());
    assertTrue(wallet.categories(OperationType.EXPENSE).isEmpty());
  }

  @Test
  void removesOperationById() {
    Operation operation = expense("Еда", "100");
    expense("Еда", "50");

    assertEquals(operation, wallet.removeOperation(operation.id()));
    assertEquals(new BigDecimal("50.00"), wallet.totalExpense());
    assertThrows(NotFoundException.class, () -> wallet.removeOperation(operation.id()));
  }

  @Test
  void idsAreNotReusedAfterRemoval() {
    expense("Еда", "100");
    Operation second = expense("Еда", "50");
    wallet.removeOperation(second.id());

    assertEquals(3, expense("Еда", "1").id());
  }

  @Test
  void addCategoryRejectsDuplicates() {
    wallet.addCategory(OperationType.EXPENSE, "Еда");

    assertThrows(ConflictException.class, () -> wallet.addCategory(OperationType.EXPENSE, "еда"));
    assertEquals("Еда", wallet.addCategory(OperationType.INCOME, "Еда"));
  }

  @Test
  void renameCategoryMovesOperationsAndBudget() {
    expense("Еда", "800");
    wallet.setBudget("Еда", new BigDecimal("4000"));

    wallet.renameCategory(OperationType.EXPENSE, "еда", "Продукты");

    assertFalse(wallet.hasCategory(OperationType.EXPENSE, "Еда"));
    assertEquals("Продукты", wallet.operations().get(0).category());
    assertEquals(Optional.of(new BigDecimal("4000.00")), wallet.budgetFor("Продукты"));
    assertEquals(1, wallet.budgets().size());
  }

  @Test
  void renameCategoryValidatesNames() {
    expense("Еда", "1");
    expense("Такси", "1");

    assertThrows(
        NotFoundException.class,
        () -> wallet.renameCategory(OperationType.EXPENSE, "Кино", "Театр"));
    assertThrows(
        ConflictException.class,
        () -> wallet.renameCategory(OperationType.EXPENSE, "Еда", "такси"));
    assertThrows(
        ValidationException.class,
        () -> wallet.renameCategory(OperationType.EXPENSE, "Еда", "Еда"));
    assertEquals("ЕДА", wallet.renameCategory(OperationType.EXPENSE, "Еда", "ЕДА"));
  }

  @Test
  void removeCategoryRequiresNoOperations() {
    expense("Еда", "1");
    wallet.setBudget("Кино", new BigDecimal("500"));

    assertThrows(
        ConflictException.class, () -> wallet.removeCategory(OperationType.EXPENSE, "Еда"));
    assertThrows(
        NotFoundException.class, () -> wallet.removeCategory(OperationType.EXPENSE, "Театр"));

    wallet.removeCategory(OperationType.EXPENSE, "Кино");
    assertFalse(wallet.hasCategory(OperationType.EXPENSE, "Кино"));
    assertTrue(wallet.budgets().isEmpty());
  }

  @Test
  void setsEditsAndRemovesBudget() {
    assertEquals(Optional.empty(), wallet.setBudget("Еда", new BigDecimal("4000")));
    assertEquals(
        Optional.of(new BigDecimal("4000.00")), wallet.setBudget("еда", new BigDecimal("900")));
    assertEquals(Optional.of(new BigDecimal("900.00")), wallet.budgetFor("ЕДА"));
    assertTrue(wallet.hasCategory(OperationType.EXPENSE, "Еда"));

    assertEquals(new BigDecimal("900.00"), wallet.removeBudget("Еда"));
    assertThrows(NotFoundException.class, () -> wallet.removeBudget("Еда"));
    assertThrows(NotFoundException.class, () -> wallet.removeBudget("Кино"));
  }

  @Test
  void rejectsNonPositiveBudget() {
    assertThrows(ValidationException.class, () -> wallet.setBudget("Еда", BigDecimal.ZERO));
    assertThrows(ValidationException.class, () -> wallet.setBudget("Еда", new BigDecimal("-1")));
    assertFalse(wallet.hasCategory(OperationType.EXPENSE, "Еда"));
  }

  @Test
  void copyIsIndependent() {
    expense("Еда", "100");
    wallet.setBudget("Еда", new BigDecimal("500"));

    Wallet copy = wallet.copy();
    copy.addOperation(OperationType.EXPENSE, "Такси", BigDecimal.TEN, NOW, "");

    assertEquals(1, wallet.operations().size());
    assertEquals(2, copy.operations().size());
    assertEquals(wallet.budgets(), copy.budgets());
  }

  @Test
  void restoreOperationKeepsIdAndRejectsDuplicates() {
    Operation stored =
        new Operation(7, OperationType.INCOME, "Зарплата", new BigDecimal("10"), NOW, "x");

    wallet.restoreOperation(stored);

    assertEquals(7, wallet.operations().get(0).id());
    assertEquals(8, income("Зарплата", "1").id());
    assertThrows(ValidationException.class, () -> wallet.restoreOperation(stored));
  }
}
