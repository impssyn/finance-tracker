package ru.mephi.finance.core.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public record Operation(
    long id,
    OperationType type,
    String category,
    BigDecimal amount,
    LocalDateTime dateTime,
    String description) {

  public Operation {
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(category, "category");
    Objects.requireNonNull(amount, "amount");
    Objects.requireNonNull(dateTime, "dateTime");
    description = description == null ? "" : description;
  }

  public Operation withCategory(String newCategory) {
    return new Operation(id, type, newCategory, amount, dateTime, description);
  }
}
