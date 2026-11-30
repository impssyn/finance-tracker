package ru.mephi.finance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConsoleAppIntegrationTest {
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

  private static final String EXAMPLE =
      """
      register alice secret1
      expense Еда 300
      expense Еда 500
      expense Развлечения 3000
      expense Коммунальные услуги 3000
      expense Такси 1500
      income Зарплата 20000
      income Зарплата 40000
      income Бонус 3000
      budget set Еда 4000
      budget set Развлечения 3000
      budget set Коммунальные услуги 2500
      """;

  @TempDir Path dataDirectory;

  // Запускает приложение целиком на заданном вводе и возвращает всё, что оно напечатало.
  private String run(String input) {
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
    ApplicationFactory.create(
            dataDirectory, new BufferedReader(new StringReader(input)), out, CLOCK)
        .run();
    return buffer.toString(StandardCharsets.UTF_8);
  }

  private static void assertContains(String output, String expected) {
    assertTrue(output.contains(expected), "Нет строки «" + expected + "» в выводе:\n" + output);
  }

  @Test
  void exampleFromSpecificationProducesExpectedReport() {
    String output = run(EXAMPLE + "stats\nexit\n");

    assertContains(output, "Общий доход: 63,000.00");
    assertContains(output, "Общие расходы: 8,300.00");
    assertContains(output, "| Зарплата  | 60,000.00 |");
    assertContains(output, "| Еда                 | 4,000.00 |    800.00 |          3,200.00 |");
    assertContains(output, "| Коммунальные услуги | 2,500.00 |  3,000.00 |           -500.00 |");
    assertContains(output, "| Развлечения         | 3,000.00 |  3,000.00 |              0.00 |");
    assertContains(output, "До свидания!");
  }

  @Test
  void walletIsSavedOnExitAndLoadedOnLogin() {
    run(EXAMPLE + "exit\n");
    assertTrue(Files.exists(dataDirectory.resolve("wallets").resolve("alice.json")));

    String output = run("login alice secret1\nbudget list\nexit\n");

    assertContains(output, "Вы вошли как alice. Операций в кошельке: 8.");
    assertContains(output, "Баланс: 54,700.00");
    assertContains(output, "| Еда                 | 4,000.00 |");
    assertContains(output, "Превышен бюджет по категории «Коммунальные услуги»");
  }

  @Test
  void walletIsSavedWhenInputEndsWithoutExit() {
    run("register alice secret1\nincome Зарплата 100\n");

    assertContains(run("login alice secret1\n"), "Баланс: 100.00");
  }

  @Test
  void commandsRequireAuthorizationAndUsersAreIsolated() {
    String output =
        run(
            """
            stats
            register alice secret1
            income Зарплата 500
            register bob secret2
            logout
            login alice wrong
            register alice other1
            register bob secret2
            stats
            exit
            """);

    assertContains(output, "Ошибка: команда доступна после входа");
    assertContains(output, "Ошибка: вы уже вошли как alice");
    assertContains(output, "Ошибка: Неверный логин или пароль");
    assertContains(output, "Ошибка: Пользователь «alice» уже зарегистрирован");
    assertContains(output, "Вы вошли как bob. Операций в кошельке: 0.");
    assertContains(output, "bob> Отчёт по кошельку пользователя bob");
  }

  @Test
  void loginAndPasswordAreBothRequired() {
    String output = run("register alice\nlogin alice\nexit\n");

    assertEquals(2, output.split("Ошибка: Нужны логин и пароль", -1).length - 1, output);
  }

  @Test
  void invalidInputIsReportedAndDoesNotStopTheLoop() {
    String output =
        run(
            """
            register alice secret1
            expense Еда abc
            expense Еда -5
            expense Еда 0
            expense Еда 10.555
            expense
            income Зарплата 100 --date 2030-01-01
            income Зарплата 100 --date завтра
            income Зарплата 100 --colour red
            budget set Еда ноль
            budget remove Кино
            category remove expense Кино
            category add gift Подарки
            stats --from 2026-12-01 --to 2026-11-01
            expense "Еда 300
            unknown-command
            help nothing
            income Зарплата 100
            stats
            exit
            """);

    assertContains(output, "Ошибка: Не указана сумма");
    assertContains(output, "Ошибка: Сумма должна быть больше нуля");
    assertContains(output, "Ошибка: Сумма может содержать не более двух знаков после запятой");
    assertContains(output, "Ошибка: Не указаны категория и сумма");
    assertContains(output, "Формат:\n  expense <категория> <сумма>");
    assertContains(output, "Ошибка: Дата операции не может быть в будущем");
    assertContains(output, "Ошибка: Некорректная дата 'завтра'");
    assertContains(output, "Ошибка: Неизвестная опция --colour");
    assertContains(output, "Ошибка: Некорректная сумма бюджета 'ноль'");
    assertContains(output, "Ошибка: Категория расходов «Кино» не найдена");
    assertContains(output, "Ошибка: Неизвестный тип 'gift'");
    assertContains(output, "не может быть позже его конца");
    assertContains(output, "Ошибка: Не закрыта кавычка");
    assertContains(output, "Ошибка: неизвестная команда 'unknown-command'");
    assertContains(output, "Ошибка: Неизвестная команда 'nothing'");
    assertFalse(output.contains("Непредвиденная ошибка"), output);
    assertContains(output, "Общий доход: 100.00");
  }

  @Test
  void alertsAppearRightAfterTheExpenseThatCausesThem() {
    String output =
        run(
            """
            register alice secret1
            income Зарплата 2000
            budget set Еда 1000
            expense Еда 700
            expense Еда 100
            expense Еда 200
            expense Еда 50
            expense Такси 950
            expense Такси 1
            exit
            """);

    String[] steps = output.split("alice> ");
    assertFalse(steps[3].contains("Предупреждение"), steps[3]);
    assertContains(steps[4], "[i] Предупреждение: Израсходовано 80.0% бюджета по категории «Еда»");
    assertContains(
        steps[5], "[i] Предупреждение: Бюджет по категории «Еда» израсходован полностью");
    assertContains(steps[6], "[!] ВНИМАНИЕ: Превышен бюджет по категории «Еда»");
    assertContains(steps[7], "[i] Предупреждение: Баланс кошелька равен нулю");
    assertContains(
        steps[8], "[!] ВНИМАНИЕ: Расходы (2,001.00) превысили доходы (2,000.00) на 1.00");
  }

  @Test
  void statisticsCanBeFilteredByCategoriesAndPeriod() {
    String output =
        run(
            """
            register alice secret1
            income Зарплата 1000 --date 2026-10-10
            expense Еда 100 --date 2026-10-15
            expense Еда 200 --date 2026-11-15
            expense Такси 300 --date 2026-11-20
            stats Еда, Кино
            stats --from 2026-11-01 --to 2026-11-30
            stats --from 2020-01-01 --to 2020-12-31
            operations --categories "Такси,Театр"
            exit
            """);

    String[] steps = output.split("alice> ");
    assertContains(steps[5], "Категория не найдена: Кино");
    assertContains(steps[5], "Общие расходы: 300.00");
    assertContains(steps[6], "Период: с 2026-11-01 по 2026-11-30");
    assertContains(steps[6], "Общий доход: 0.00");
    assertContains(steps[6], "Общие расходы: 500.00");
    assertContains(steps[7], "Нет операций, соответствующих условиям выборки.");
    assertContains(steps[8], "Категория не найдена: Театр");
    assertContains(steps[8], "Операций: 1 | доходы: 0.00 | расходы: 300.00");
  }

  @Test
  void categoriesAndBudgetsCanBeEdited() {
    String output =
        run(
            """
            register alice secret1
            category add expense Коммунальные услуги
            category add expense коммунальные услуги
            budget set Коммунальные услуги 2500
            budget set Коммунальные услуги 3000
            expense Коммунальные услуги 2900
            category rename expense "Коммунальные услуги" ЖКХ
            category list
            budget remove ЖКХ
            budget list
            category remove expense ЖКХ
            category add income Подарки
            category remove income Подарки
            exit
            """);

    assertContains(output, "Создана категория расходов «Коммунальные услуги».");
    assertContains(output, "Ошибка: Категория расходов «коммунальные услуги» уже существует");
    assertContains(output, "изменён: 2,500.00 -> 3,000.00");
    assertContains(output, "Израсходовано 96.7% бюджета");
    assertContains(output, "| расход | ЖКХ       |        1 | 2,900.00 | 3,000.00 |");
    assertContains(output, "Бюджет 3,000.00 по категории «ЖКХ» удалён.");
    assertContains(output, "(бюджеты не установлены)");
    assertContains(output, "Ошибка: Нельзя удалить категорию «ЖКХ»: по ней есть операции (1)");
    assertContains(output, "Категория доходов «Подарки» удалена.");
  }

  @Test
  void transferMovesMoneyBetweenUsers() {
    String output =
        run(
            """
            register bob secret2
            logout
            register alice secret1
            income Зарплата 1000
            transfer bob 2000
            transfer carol 10
            transfer alice 10
            transfer bob 250.50 за обед
            logout
            login bob secret2
            operations
            exit
            """);

    assertContains(output, "Ошибка: Недостаточно средств для перевода");
    assertContains(output, "Ошибка: Пользователь «carol» не найден");
    assertContains(output, "Ошибка: Нельзя перевести деньги самому себе");
    assertContains(output, "Перевод выполнен.");
    assertContains(output, "Баланс: 749.50");
    assertContains(output, "Вы вошли как bob. Операций в кошельке: 1.");
    assertContains(output, "| +250.50 | Перевод от alice: за обед |");
  }

  @Test
  void exportAndImportRoundTrip() throws IOException {
    Path snapshot = dataDirectory.resolve("out").resolve("snapshot.json");
    Path report = dataDirectory.resolve("out").resolve("report.txt");

    String output =
        run(
            EXAMPLE
                + String.join(
                    "\n",
                    "export " + snapshot,
                    "stats --out " + report,
                    "budget remove Еда",
                    "expense Еда 100",
                    "import " + snapshot,
                    "budget list",
                    "logout",
                    "register bob secret2",
                    "import " + snapshot,
                    "import " + report,
                    "import " + dataDirectory.resolve("missing.json"),
                    "export",
                    "stats",
                    "exit",
                    ""));

    assertTrue(Files.readString(snapshot).contains("\"Коммунальные услуги\": \"2500.00\""));
    assertTrue(Files.readString(report).contains("Общий доход: 63,000.00"));
    assertContains(output, "alice> Кошелёк заменён снимком из файла. Операций в кошельке: 8.");
    assertContains(output, "| Еда                 | 4,000.00 |    800.00 |");
    assertContains(output, "bob> Кошелёк заменён снимком из файла. Операций в кошельке: 8.");
    assertContains(output, "Ошибка: Некорректный снимок кошелька");
    assertContains(output, "Ошибка: Файл не найден");
    assertContains(output, "Ошибка: Не указан путь к файлу");
    assertContains(output, "bob> Отчёт по кошельку пользователя bob");
    assertFalse(output.contains("gson"), output);
  }

  @Test
  void helpListsCommandsAndShowsExamples() {
    String output = run("help\nhelp expense\nexit\n");

    for (String command :
        new String[] {"register", "login", "income", "expense", "budget", "stats", "transfer"}) {
      assertContains(output, "| " + command);
    }
    assertContains(output, "expense - Добавить расход");
    assertContains(output, "Примеры:\n  expense Еда 300");
  }
}
