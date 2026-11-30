package ru.mephi.finance.core.model;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import ru.mephi.finance.core.exception.ValidationException;

public record OperationFilter(Set<String> categories, LocalDate from, LocalDate to) {

  public OperationFilter {
    TreeSet<String> normalized = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    if (categories != null) {
      for (String category : categories) {
        if (category != null && !category.isBlank()) {
          normalized.add(category.trim().replaceAll("\\s+", " "));
        }
      }
    }
    categories = Collections.unmodifiableSet(normalized);
    if (from != null && to != null && from.isAfter(to)) {
      throw new ValidationException(
          "Начало периода (" + from + ") не может быть позже его конца (" + to + ")");
    }
  }

  public static OperationFilter all() {
    return new OperationFilter(Set.of(), null, null);
  }

  public static OperationFilter ofCategories(Collection<String> categories) {
    return new OperationFilter(Set.copyOf(categories), null, null);
  }

  public static OperationFilter ofPeriod(LocalDate from, LocalDate to) {
    return new OperationFilter(Set.of(), from, to);
  }

  public boolean hasCategories() {
    return !categories.isEmpty();
  }

  public boolean hasPeriod() {
    return from != null || to != null;
  }

  public boolean acceptsCategory(String category) {
    return categories.isEmpty() || categories.contains(category);
  }

  public boolean matches(Operation operation) {
    LocalDate date = operation.dateTime().toLocalDate();
    return acceptsCategory(operation.category())
        && (from == null || !date.isBefore(from))
        && (to == null || !date.isAfter(to));
  }

  public List<String> categoryList() {
    return List.copyOf(categories);
  }
}
