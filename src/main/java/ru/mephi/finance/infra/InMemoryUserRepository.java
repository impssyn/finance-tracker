package ru.mephi.finance.infra;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import ru.mephi.finance.core.model.User;
import ru.mephi.finance.core.port.UserRepository;

public class InMemoryUserRepository implements UserRepository {
  private final Map<String, User> users = new HashMap<>();

  @Override
  public Optional<User> findByLogin(String login) {
    return Optional.ofNullable(users.get(login));
  }

  @Override
  public boolean exists(String login) {
    return users.containsKey(login);
  }

  @Override
  public void save(User user) {
    users.put(user.login(), user);
  }

  protected Map<String, User> all() {
    return users;
  }
}
