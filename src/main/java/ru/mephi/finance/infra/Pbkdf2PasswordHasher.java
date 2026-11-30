package ru.mephi.finance.infra;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import ru.mephi.finance.core.port.PasswordHasher;

public final class Pbkdf2PasswordHasher implements PasswordHasher {
  private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
  private static final int ITERATIONS = 65_536;
  private static final int KEY_LENGTH_BITS = 256;
  private static final int SALT_LENGTH_BYTES = 16;

  private final SecureRandom random = new SecureRandom();

  @Override
  public String generateSalt() {
    byte[] salt = new byte[SALT_LENGTH_BYTES];
    random.nextBytes(salt);
    return Base64.getEncoder().encodeToString(salt);
  }

  @Override
  public String hash(String password, String salt) {
    PBEKeySpec spec =
        new PBEKeySpec(
            password.toCharArray(), Base64.getDecoder().decode(salt), ITERATIONS, KEY_LENGTH_BITS);
    try {
      byte[] hash = SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
      return Base64.getEncoder().encodeToString(hash);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("Алгоритм " + ALGORITHM + " недоступен", e);
    } finally {
      spec.clearPassword();
    }
  }
}
