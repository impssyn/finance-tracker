package ru.mephi.finance.core.exception;

public class AuthenticationException extends FinanceException {
  private static final long serialVersionUID = 1L;

  public AuthenticationException(String message) {
    super(message);
  }
}
