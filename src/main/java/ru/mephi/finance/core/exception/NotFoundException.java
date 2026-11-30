package ru.mephi.finance.core.exception;

public class NotFoundException extends FinanceException {
  private static final long serialVersionUID = 1L;

  public NotFoundException(String message) {
    super(message);
  }
}
