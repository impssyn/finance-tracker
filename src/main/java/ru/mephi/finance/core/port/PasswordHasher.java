package ru.mephi.finance.core.port;

public interface PasswordHasher {
  String generateSalt();

  String hash(String password, String salt);
}
