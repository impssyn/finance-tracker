package ru.mephi.finance.core.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.mephi.finance.core.exception.AuthenticationException;
import ru.mephi.finance.core.exception.ConflictException;
import ru.mephi.finance.core.exception.ValidationException;
import ru.mephi.finance.core.model.User;
import ru.mephi.finance.infra.InMemoryUserRepository;
import ru.mephi.finance.infra.Pbkdf2PasswordHasher;

class AuthServiceTest {
  private final AuthService auth =
      new AuthService(new InMemoryUserRepository(), new Pbkdf2PasswordHasher());

  @Test
  void registersAndAuthenticatesSeveralUsers() {
    auth.register("alice", "secret1");
    auth.register("bob", "secret2");

    assertEquals("alice", auth.authenticate("alice", "secret1").login());
    assertEquals("bob", auth.authenticate("BOB", "secret2").login());
  }

  @Test
  void storesHashInsteadOfPassword() {
    User alice = auth.register("alice", "secret1");
    User bob = auth.register("bob", "secret1");

    assertNotEquals("secret1", alice.passwordHash());
    assertNotEquals(alice.passwordHash(), bob.passwordHash());
  }

  @Test
  void rejectsWrongCredentials() {
    auth.register("alice", "secret1");

    assertThrows(AuthenticationException.class, () -> auth.authenticate("alice", "wrong"));
    assertThrows(AuthenticationException.class, () -> auth.authenticate("nobody", "secret1"));
    assertThrows(AuthenticationException.class, () -> auth.authenticate("alice", ""));
    assertThrows(AuthenticationException.class, () -> auth.authenticate(null, "secret1"));
  }

  @Test
  void rejectsDuplicateLoginIgnoringCase() {
    auth.register("alice", "secret1");

    assertThrows(ConflictException.class, () -> auth.register("Alice", "other1"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "ab", "имя", "a b c", "../etc", ".hidden", "with/slash"})
  void rejectsInvalidLogins(String login) {
    assertThrows(ValidationException.class, () -> auth.register(login, "secret1"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "123", "with space"})
  void rejectsInvalidPasswords(String password) {
    assertThrows(ValidationException.class, () -> auth.register("alice", password));
  }
}
