package ru.mephi.finance.core.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import ru.mephi.finance.core.exception.ConflictException;
import ru.mephi.finance.core.exception.NotFoundException;
import ru.mephi.finance.core.exception.ValidationException;

/**
 * Баланс отдельно не хранится, а считается по операциям, поэтому не может разойтись с историей.
 * Названия категорий сравниваются без учёта регистра, но показываются так, как были введены.
 */
public final class Wallet {
  public static final int MAX_CATEGORY_LENGTH = 50;
  public static final int MAX_DESCRIPTION_LENGTH = 200;

  private final String owner;
  private final List<Operation> operations = new ArrayList<>();
  private final Map<OperationType, NavigableSet<String>> categories =
      new EnumMap<>(OperationType.class);
  private final NavigableMap<String, BigDecimal> budgets =
      new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
  private long nextOperationId = 1;

  public Wallet(String owner) {
    this.owner = Objects.requireNonNull(owner, "owner");
    for (OperationType type : OperationType.values()) {
      categories.put(type, new TreeSet<>(String.CASE_INSENSITIVE_ORDER));
    }
  }

  public String owner() {
    return owner;
  }

  public Operation addOperation(
      OperationType type,
      String category,
      BigDecimal amount,
      LocalDateTime dateTime,
      String description) {
    Operation operation =
        buildOperation(nextOperationId, type, category, amount, dateTime, description);
    operations.add(operation);
    nextOperationId++;
    return operation;
  }

  // Для загрузки из файла: номер операции сохраняется как был.
  public Operation restoreOperation(Operation source) {
    Objects.requireNonNull(source, "source");
    if (source.id() <= 0) {
      throw new ValidationException("Номер операции должен быть положительным: " + source.id());
    }
    if (operations.stream().anyMatch(existing -> existing.id() == source.id())) {
      throw new ValidationException("Повторяющийся номер операции: " + source.id());
    }
    Operation operation =
        buildOperation(
            source.id(),
            source.type(),
            source.category(),
            source.amount(),
            source.dateTime(),
            source.description());
    operations.add(operation);
    nextOperationId = Math.max(nextOperationId, operation.id() + 1);
    return operation;
  }

  private Operation buildOperation(
      long id,
      OperationType type,
      String category,
      BigDecimal amount,
      LocalDateTime dateTime,
      String description) {
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(dateTime, "dateTime");
    BigDecimal normalizedAmount = Money.normalize(amount);
    String normalizedDescription = normalizeDescription(description);
    String canonicalCategory = ensureCategory(type, category);
    return new Operation(
        id, type, canonicalCategory, normalizedAmount, dateTime, normalizedDescription);
  }

  public Operation removeOperation(long id) {
    for (int i = 0; i < operations.size(); i++) {
      if (operations.get(i).id() == id) {
        return operations.remove(i);
      }
    }
    throw new NotFoundException("Операция #" + id + " не найдена");
  }

  public List<Operation> operations() {
    return Collections.unmodifiableList(operations);
  }

  public BigDecimal total(OperationType type) {
    return operations.stream()
        .filter(operation -> operation.type() == type)
        .map(Operation::amount)
        .reduce(Money.ZERO, BigDecimal::add);
  }

  public BigDecimal total(OperationType type, String category) {
    return operations.stream()
        .filter(operation -> operation.type() == type)
        .filter(operation -> operation.category().equalsIgnoreCase(category))
        .map(Operation::amount)
        .reduce(Money.ZERO, BigDecimal::add);
  }

  public BigDecimal totalIncome() {
    return total(OperationType.INCOME);
  }

  public BigDecimal totalExpense() {
    return total(OperationType.EXPENSE);
  }

  public BigDecimal balance() {
    return totalIncome().subtract(totalExpense());
  }

  public String addCategory(OperationType type, String name) {
    String normalized = normalizeCategoryName(name);
    if (findCategory(type, normalized).isPresent()) {
      throw new ConflictException(
          "Категория " + type.genitivePlural() + " «" + normalized + "» уже существует");
    }
    categories.get(type).add(normalized);
    return normalized;
  }

  public Optional<String> findCategory(OperationType type, String name) {
    if (name == null || name.isBlank()) {
      return Optional.empty();
    }
    String key = collapseSpaces(name);
    String candidate = categories.get(type).floor(key);
    return candidate != null && candidate.equalsIgnoreCase(key)
        ? Optional.of(candidate)
        : Optional.empty();
  }

  public boolean hasCategory(OperationType type, String name) {
    return findCategory(type, name).isPresent();
  }

  public boolean hasCategory(String name) {
    return hasCategory(OperationType.INCOME, name) || hasCategory(OperationType.EXPENSE, name);
  }

  public SortedSet<String> categories(OperationType type) {
    return Collections.unmodifiableSortedSet(categories.get(type));
  }

  public String renameCategory(OperationType type, String oldName, String newName) {
    String current = requireCategory(type, oldName);
    String target = normalizeCategoryName(newName);
    if (current.equals(target)) {
      throw new ValidationException("Новое название совпадает со старым");
    }
    NavigableSet<String> names = categories.get(type);
    if (!current.equalsIgnoreCase(target) && names.contains(target)) {
      throw new ConflictException(
          "Категория " + type.genitivePlural() + " «" + target + "» уже существует");
    }
    names.remove(current);
    names.add(target);
    operations.replaceAll(
        operation ->
            operation.type() == type && operation.category().equals(current)
                ? operation.withCategory(target)
                : operation);
    if (type == OperationType.EXPENSE) {
      BigDecimal limit = budgets.remove(current);
      if (limit != null) {
        budgets.put(target, limit);
      }
    }
    return target;
  }

  public String removeCategory(OperationType type, String name) {
    String current = requireCategory(type, name);
    long used =
        operations.stream()
            .filter(operation -> operation.type() == type)
            .filter(operation -> operation.category().equals(current))
            .count();
    if (used > 0) {
      throw new ConflictException(
          "Нельзя удалить категорию «"
              + current
              + "»: по ней есть операции ("
              + used
              + "). Удалите их или переименуйте категорию");
    }
    categories.get(type).remove(current);
    if (type == OperationType.EXPENSE) {
      budgets.remove(current);
    }
    return current;
  }

  private String requireCategory(OperationType type, String name) {
    return findCategory(type, name)
        .orElseThrow(
            () ->
                new NotFoundException(
                    "Категория "
                        + type.genitivePlural()
                        + " «"
                        + (name == null ? "" : name.trim())
                        + "» не найдена"));
  }

  private String ensureCategory(OperationType type, String name) {
    String normalized = normalizeCategoryName(name);
    Optional<String> existing = findCategory(type, normalized);
    if (existing.isPresent()) {
      return existing.get();
    }
    categories.get(type).add(normalized);
    return normalized;
  }

  public Optional<BigDecimal> setBudget(String category, BigDecimal limit) {
    BigDecimal normalizedLimit = Money.normalize(limit);
    String canonical = ensureCategory(OperationType.EXPENSE, category);
    return Optional.ofNullable(budgets.put(canonical, normalizedLimit));
  }

  public BigDecimal removeBudget(String category) {
    String canonical = requireCategory(OperationType.EXPENSE, category);
    BigDecimal removed = budgets.remove(canonical);
    if (removed == null) {
      throw new NotFoundException("Для категории «" + canonical + "» бюджет не установлен");
    }
    return removed;
  }

  public Optional<BigDecimal> budgetFor(String category) {
    return category == null
        ? Optional.empty()
        : Optional.ofNullable(budgets.get(collapseSpaces(category)));
  }

  public SortedMap<String, BigDecimal> budgets() {
    return Collections.unmodifiableSortedMap(budgets);
  }

  public Wallet copy() {
    Wallet copy = new Wallet(owner);
    copy.replaceWith(this);
    return copy;
  }

  public void replaceWith(Wallet other) {
    Objects.requireNonNull(other, "other");
    if (other == this) {
      return;
    }
    operations.clear();
    operations.addAll(other.operations);
    budgets.clear();
    budgets.putAll(other.budgets);
    for (OperationType type : OperationType.values()) {
      NavigableSet<String> names = categories.get(type);
      names.clear();
      names.addAll(other.categories.get(type));
    }
    nextOperationId = other.nextOperationId;
  }

  public static String normalizeCategoryName(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ValidationException("Название категории не может быть пустым");
    }
    String name = collapseSpaces(raw);
    if (name.length() > MAX_CATEGORY_LENGTH) {
      throw new ValidationException(
          "Название категории слишком длинное: максимум " + MAX_CATEGORY_LENGTH + " символов");
    }
    if (name.contains(",")) {
      throw new ValidationException("Название категории не должно содержать запятую");
    }
    if (name.startsWith("--")) {
      throw new ValidationException("Название категории не должно начинаться с «--»");
    }
    if (name.chars().anyMatch(Character::isISOControl)) {
      throw new ValidationException("Название категории содержит недопустимые символы");
    }
    return name;
  }

  private static String normalizeDescription(String raw) {
    if (raw == null) {
      return "";
    }
    String description = collapseSpaces(raw);
    if (description.length() > MAX_DESCRIPTION_LENGTH) {
      throw new ValidationException(
          "Описание слишком длинное: максимум " + MAX_DESCRIPTION_LENGTH + " символов");
    }
    return description;
  }

  private static String collapseSpaces(String text) {
    return text.trim().replaceAll("\\s+", " ");
  }
}
