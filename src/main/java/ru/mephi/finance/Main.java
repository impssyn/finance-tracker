package ru.mephi.finance;

import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import ru.mephi.finance.cli.ConsoleApp;
import ru.mephi.finance.core.exception.FinanceException;

public final class Main {
  private Main() {}

  public static void main(String[] args) {
    Path dataDirectory =
        Path.of(args.length > 0 ? args[0] : System.getProperty("finance.data.dir", "data"));
    Charset charset = consoleCharset();
    PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, charset);
    BufferedReader in = new BufferedReader(new InputStreamReader(System.in, charset));
    try {
      ConsoleApp app = ApplicationFactory.create(dataDirectory, in, out, Clock.systemDefaultZone());
      // по Ctrl+C кошелёк тоже должен сохраниться; после обычного выхода сеанс уже закрыт
      Runtime.getRuntime().addShutdownHook(new Thread(app::saveSession));
      app.run();
    } catch (FinanceException e) {
      out.println("Ошибка запуска: " + e.getMessage());
      System.exit(1);
    }
  }

  // Если ввод-вывод перенаправлен, System.console() нет - берём UTF-8.
  private static Charset consoleCharset() {
    String configured = System.getProperty("finance.console.encoding");
    if (configured != null && Charset.isSupported(configured)) {
      return Charset.forName(configured);
    }
    return System.console() != null ? System.console().charset() : StandardCharsets.UTF_8;
  }
}
