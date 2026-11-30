package ru.mephi.finance.core.port;

import java.util.Optional;
import ru.mephi.finance.core.model.User;

public interface UserRepository {
  Optional<User> findByLogin(String login);

  boolean exists(String login);

  void save(User user);
}
