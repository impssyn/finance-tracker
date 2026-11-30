package ru.mephi.finance.infra;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import ru.mephi.finance.core.exception.StorageException;
import ru.mephi.finance.core.model.User;

public final class FileUserRepository extends InMemoryUserRepository {
  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

  private final Path file;

  public FileUserRepository(Path file) {
    this.file = file;
    load();
  }

  @Override
  public void save(User user) {
    super.save(user);
    persist();
  }

  private void load() {
    if (!Files.exists(file)) {
      return;
    }
    try {
      String json = Files.readString(file, StandardCharsets.UTF_8);
      UserDto[] stored = GSON.fromJson(json, UserDto[].class);
      if (stored == null) {
        return;
      }
      for (UserDto dto : stored) {
        if (dto == null || dto.login == null || dto.passwordHash == null || dto.salt == null) {
          throw new StorageException("Файл пользователей повреждён: " + file);
        }
        super.save(new User(dto.login, dto.passwordHash, dto.salt));
      }
    } catch (IOException | JsonParseException e) {
      throw new StorageException("Не удалось прочитать файл пользователей " + file, e);
    }
  }

  private void persist() {
    List<UserDto> stored = new ArrayList<>();
    all().values().stream()
        .sorted(Comparator.comparing(User::login))
        .forEach(user -> stored.add(new UserDto(user.login(), user.passwordHash(), user.salt())));
    try {
      FileIo.writeAtomically(file, GSON.toJson(stored));
    } catch (IOException e) {
      throw new StorageException("Не удалось сохранить файл пользователей " + file, e);
    }
  }

  private static final class UserDto {
    String login;
    String passwordHash;
    String salt;

    UserDto(String login, String passwordHash, String salt) {
      this.login = login;
      this.passwordHash = passwordHash;
      this.salt = salt;
    }
  }
}
