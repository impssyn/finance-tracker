package ru.mephi.finance.core.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;
import ru.mephi.finance.core.exception.ValidationException;

public final class Money {
  public static final int SCALE = 2;

  public static final BigDecimal MAX = new BigDecimal("1000000000000");

  public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, RoundingMode.UNNECESSARY);

  private static final Pattern NUMBER = Pattern.compile("[+-]?\\d+(\\.\\d+)?");
  private static final Pattern AMBIGUOUS_COMMA = Pattern.compile("[+-]?\\d{1,3}(,\\d{3})+");
  private static final Pattern AMOUNT_LIKE = Pattern.compile("[+-]?\\d[\\d.,_]*");

  private Money() {}

  public static BigDecimal parse(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ValidationException("Сумма не указана");
    }
    String text = raw.trim().replace("_", "").replace(" ", "");
    // 63,000.50 - запятая отделяет тысячи; 12,5 - дробную часть. А вот 1,500 можно понять
    // и так, и так, поэтому такую запись не принимаем.
    if (AMBIGUOUS_COMMA.matcher(text).matches()) {
      throw new ValidationException(
          "Неоднозначная сумма '" + raw.trim() + "': напишите без запятой, например 1500 или 1.5");
    }
    if (text.contains(",") && text.contains(".")) {
      text = text.replace(",", "");
    } else {
      text = text.replace(',', '.');
    }
    if (!NUMBER.matcher(text).matches()) {
      throw new ValidationException(
          "Некорректная сумма '"
              + raw.trim()
              + "': ожидается положительное число, например 1500 или 99.90");
    }
    return normalize(new BigDecimal(text));
  }

  public static boolean looksLikeAmount(String token) {
    return token != null && AMOUNT_LIKE.matcher(token).matches();
  }

  public static BigDecimal normalize(BigDecimal amount) {
    if (amount == null) {
      throw new ValidationException("Сумма не указана");
    }
    if (amount.signum() <= 0) {
      throw new ValidationException("Сумма должна быть больше нуля");
    }
    if (amount.stripTrailingZeros().scale() > SCALE) {
      throw new ValidationException("Сумма может содержать не более двух знаков после запятой");
    }
    if (amount.compareTo(MAX) > 0) {
      throw new ValidationException("Слишком большая сумма: максимум " + format(MAX));
    }
    return amount.setScale(SCALE, RoundingMode.UNNECESSARY);
  }

  public static String format(BigDecimal amount) {
    DecimalFormat format =
        new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
    return format.format(amount);
  }
}
