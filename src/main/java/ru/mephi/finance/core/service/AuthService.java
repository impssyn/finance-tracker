package ru.mephi.finance.core.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.regex.Pattern;
import ru.mephi.finance.core.exception.AuthenticationException;
import ru.mephi.finance.core.exception.ConflictException;
import ru.mephi.finance.core.exception.ValidationException;
import ru.mephi.finance.core.model.User;
import ru.mephi.finance.core.port.PasswordHasher;
import ru.mephi.finance.core.port.UserRepository;

public final class AuthService {
  public static final int MIN_PASSWORD_LENGTH = 4;
  public static final int MAX_PASSWORD_LENGTH = 64;

  private static final Pattern LOGIN = Pattern.compile("[a-z0-9_][a-z0-9_.-]{2,31}");

  private final UserRepository users;
  private final PasswordHasher hasher;

  public AuthService(UserRepository users, PasswordHasher hasher) {
    this.users = users;
    this.hasher = hasher;
  }

  public User register(String login, String password) {
    String normalizedLogin = normalizeLogin(login);
    validatePassword(password);
    if (users.exists(normalizedLogin)) {
      throw new ConflictException("Пользователь «" + normalizedLogin + "» уже зарегистрирован");
    }
    String salt = hasher.generateSalt();
    User user = new User(normalizedLogin, hasher.hash(password, salt), salt);
    users.save(user);
    return user;
  }

  public User authenticate(String login, String password) {
    if (login == null || login.isBlank() || password == null || password.isEmpty()) {
      throw new AuthenticationException("Укажите логин и пароль");
    }
    User user =
        users
            .findByLogin(login.trim().toLowerCase(Locale.ROOT))
            .orElseThrow(() -> new AuthenticationException("Неверный логин или пароль"));
    byte[] expected = user.passwordHash().getBytes(StandardCharsets.UTF_8);
    byte[] actual = hasher.hash(password, user.salt()).getBytes(StandardCharsets.UTF_8);
    if (!MessageDigest.isEqual(expected, actual)) {
      throw new AuthenticationException("Неверный логин или пароль");
    }
    return user;
  }

  public static String normalizeLogin(String login) {
    if (login == null || login.isBlank()) {
      throw new ValidationException("Логин не может быть пустым");
    }
    String normalized = login.trim().toLowerCase(Locale.ROOT);
    if (!LOGIN.matcher(normalized).matches()) {
      throw new ValidationException(
          "Некорректный логин '"
              + login.trim()
              + "': от 3 до 32 символов - латинские буквы, цифры, «_», «.» и «-»");
    }
    return normalized;
  }

  private static void validatePassword(String password) {
    if (password == null || password.isEmpty()) {
      throw new ValidationException("Пароль не может быть пустым");
    }
    if (password.length() < MIN_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH) {
      throw new ValidationException(
          "Длина пароля должна быть от "
              + MIN_PASSWORD_LENGTH
              + " до "
              + MAX_PASSWORD_LENGTH
              + " символов");
    }
    if (password.chars().anyMatch(Character::isWhitespace)) {
      throw new ValidationException("Пароль не должен содержать пробелы");
    }
  }
}
