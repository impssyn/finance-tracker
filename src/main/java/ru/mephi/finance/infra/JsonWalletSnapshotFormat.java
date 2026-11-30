package ru.mephi.finance.infra;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ru.mephi.finance.core.exception.FinanceException;
import ru.mephi.finance.core.exception.StorageException;
import ru.mephi.finance.core.model.Operation;
import ru.mephi.finance.core.model.OperationType;
import ru.mephi.finance.core.model.Wallet;
import ru.mephi.finance.core.port.WalletSnapshotFormat;

public final class JsonWalletSnapshotFormat implements WalletSnapshotFormat {
  private static final int VERSION = 1;
  private static final Gson GSON =
      new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

  @Override
  public void write(Wallet wallet, Writer writer) throws IOException {
    WalletDto dto = new WalletDto();
    dto.version = VERSION;
    dto.owner = wallet.owner();
    dto.incomeCategories = new ArrayList<>(wallet.categories(OperationType.INCOME));
    dto.expenseCategories = new ArrayList<>(wallet.categories(OperationType.EXPENSE));
    dto.budgets = new LinkedHashMap<>();
    wallet.budgets().forEach((category, limit) -> dto.budgets.put(category, limit.toPlainString()));
    dto.operations = new ArrayList<>();
    for (Operation operation : wallet.operations()) {
      OperationDto item = new OperationDto();
      item.id = operation.id();
      item.type = operation.type().name();
      item.category = operation.category();
      item.amount = operation.amount().toPlainString();
      item.dateTime = operation.dateTime().toString();
      item.description = operation.description();
      dto.operations.add(item);
    }
    try {
      GSON.toJson(dto, writer);
    } catch (JsonParseException e) {
      throw new IOException(e);
    }
  }

  @Override
  public Wallet read(Reader reader, String owner) throws IOException {
    try {
      WalletDto dto = GSON.fromJson(reader, WalletDto.class);
      if (dto == null) {
        throw new StorageException("Некорректный снимок кошелька: файл пуст");
      }
      if (dto.version > VERSION) {
        throw new StorageException(
            "Некорректный снимок кошелька: неподдерживаемая версия формата " + dto.version);
      }
      Wallet wallet = new Wallet(owner);
      for (String category : orEmpty(dto.incomeCategories)) {
        wallet.addCategory(OperationType.INCOME, category);
      }
      for (String category : orEmpty(dto.expenseCategories)) {
        wallet.addCategory(OperationType.EXPENSE, category);
      }
      for (OperationDto item : orEmpty(dto.operations)) {
        wallet.restoreOperation(toOperation(item));
      }
      if (dto.budgets != null) {
        for (Map.Entry<String, String> budget : dto.budgets.entrySet()) {
          wallet.setBudget(budget.getKey(), new BigDecimal(require(budget.getValue(), "budget")));
        }
      }
      return wallet;
    } catch (StorageException e) {
      throw e;
    } catch (JsonParseException e) {
      throw new StorageException(
          "Некорректный снимок кошелька: содержимое не является JSON-снимком кошелька", e);
    } catch (FinanceException | DateTimeParseException | IllegalArgumentException e) {
      throw new StorageException("Некорректный снимок кошелька: " + e.getMessage(), e);
    }
  }

  private static Operation toOperation(OperationDto item) {
    if (item == null) {
      throw new StorageException("Некорректный снимок кошелька: пустая запись операции");
    }
    return new Operation(
        item.id,
        OperationType.valueOf(require(item.type, "type")),
        require(item.category, "category"),
        new BigDecimal(require(item.amount, "amount")),
        LocalDateTime.parse(require(item.dateTime, "dateTime")),
        item.description);
  }

  private static String require(String value, String field) {
    if (value == null) {
      throw new StorageException("Некорректный снимок кошелька: не заполнено поле «" + field + "»");
    }
    return value;
  }

  private static <T> List<T> orEmpty(List<T> list) {
    return list == null ? List.of() : list;
  }

  private static final class WalletDto {
    int version;
    String owner;
    List<String> incomeCategories;
    List<String> expenseCategories;
    Map<String, String> budgets;
    List<OperationDto> operations;
  }

  private static final class OperationDto {
    long id;
    String type;
    String category;
    String amount;
    String dateTime;
    String description;
  }
}
