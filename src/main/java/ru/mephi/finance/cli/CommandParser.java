package ru.mephi.finance.cli;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import ru.mephi.finance.core.exception.ValidationException;

/**
 * Слова делятся по пробелам, значение с пробелами берётся в кавычки. Слово с "--" в начале - опция,
 * следующее слово - её значение.
 */
public final class CommandParser {

  public ParsedCommand parse(String line) {
    List<Token> tokens = tokenize(line);
    if (tokens.isEmpty()) {
      throw new ValidationException("Пустая команда");
    }
    String name = tokens.get(0).text().toLowerCase(Locale.ROOT);
    List<String> args = new ArrayList<>();
    Map<String, String> options = new LinkedHashMap<>();
    for (int i = 1; i < tokens.size(); i++) {
      Token token = tokens.get(i);
      if (!token.isOption()) {
        args.add(token.text());
        continue;
      }
      String option = token.text().substring(2).toLowerCase(Locale.ROOT);
      if (i + 1 >= tokens.size() || tokens.get(i + 1).isOption()) {
        throw new ValidationException("Для опции --" + option + " не указано значение");
      }
      if (options.containsKey(option)) {
        throw new ValidationException("Опция --" + option + " указана несколько раз");
      }
      options.put(option, tokens.get(++i).text());
    }
    return new ParsedCommand(name, args, options);
  }

  private static List<Token> tokenize(String line) {
    List<Token> tokens = new ArrayList<>();
    StringBuilder current = new StringBuilder();
    boolean inToken = false;
    boolean wasQuoted = false;
    char quote = 0;
    for (int i = 0; i < line.length(); i++) {
      char c = line.charAt(i);
      if (quote != 0) {
        if (c == quote) {
          quote = 0;
        } else {
          current.append(c);
        }
      } else if (c == '"' || c == '\'') {
        quote = c;
        inToken = true;
        wasQuoted = true;
      } else if (Character.isWhitespace(c)) {
        if (inToken) {
          tokens.add(new Token(current.toString(), wasQuoted));
          current.setLength(0);
          inToken = false;
          wasQuoted = false;
        }
      } else {
        current.append(c);
        inToken = true;
      }
    }
    if (quote != 0) {
      throw new ValidationException("Не закрыта кавычка " + quote);
    }
    if (inToken) {
      tokens.add(new Token(current.toString(), wasQuoted));
    }
    return tokens;
  }

  private record Token(String text, boolean quoted) {
    boolean isOption() {
      return !quoted && text.length() > 2 && text.startsWith("--");
    }
  }
}
