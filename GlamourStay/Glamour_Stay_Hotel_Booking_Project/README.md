# Glamour Stay — сервис бронирования отелей

Учебный проект по ООП на Java 25 и Spring Boot 4.1.1. В приложении есть веб-интерфейс, REST API и файловая реляционная база H2. Архитектура разделена на `Controller → Service → Repository → Database`. 

## Что умеет приложение

- искать отели по городу и названию;
- показывать типы и номера отеля, фильтровать номера по вместимости и цене;
- искать свободные номера на даты с проверкой вместимости и пересечения бронирований;
- создавать, подтверждать и отменять бронирования;
- рассчитывать количество ночей и итоговую стоимость, сохраняя цену за ночь в бронировании;
- показывать список бронирований и статистику, в том числе группировку по статусам;
- возвращать понятные JSON-ошибки, если отель/номер не найден или нарушено бизнес-правило.

При первом запуске добавляются демонстрационные отели, типы номеров и клиенты. Демо-данные не добавляются повторно при каждом перезапуске.

## Запуск на компьютере

Для самого простого запуска нужны только **JDK 25** и сам проект. База H2 уже подключена к приложению и создаётся автоматически в виде файла. 

### Вариант 1. Через OpenIDE / IntelliJ IDEA

1. Распакуйте архив проекта в обычную папку.
2. Откройте папку, в которую распаковали архив: внутри неё должен лежать `pom.xml`. Не открывайте только вложенную папку `src`.
3. В настройках проекта выберите **JDK 25** (Project SDK). Если IDE предложит загрузить зависимости Maven, согласитесь.
4. Откройте `src/main/java/ru/student/glamourstay/GlamourStayApplication.java` и нажмите зелёный треугольник рядом с `main` или вверху IDE.
5. Дождитесь сообщения о запуске Spring Boot и откройте **http://localhost:8080**.

### Вариант 2. Через PowerShell в Windows

1. В OpenIDE откройте проект, затем меню **View → Tool Windows → Terminal**. Проверьте, что текущая папка содержит `pom.xml`.
2. Запустите приложение командой:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   Если Windows пишет, что команда не найдена или не удаётся скачать Maven, откройте Maven Tool Window в IDE, загрузите проект через `pom.xml` и запустите цель `spring-boot:run`.
3. Откройте **http://localhost:8080**.

На macOS/Linux команда такая:

```bash
chmod +x mvnw
./mvnw spring-boot:run
```

### Проверка сборки и тестов

Windows PowerShell:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd clean package
```

macOS/Linux:

```bash
./mvnw clean test
./mvnw clean package
```

### Где хранится база данных

При первом запуске H2 сама создаст файл `glamour-stay-db.mv.db` в корне проекта — рядом с `pom.xml`. Это файловая реляционная база данных: созданные отели, номера и бронирования сохраняются после остановки и повторного запуска приложения. Не удаляйте этот файл, если хотите сохранить данные.

Дополнительно доступна консоль базы данных: **http://localhost:8080/h2-console**. В ней укажите:

- **JDBC URL:** `jdbc:h2:file:./glamour-stay-db;DB_CLOSE_ON_EXIT=FALSE`
- **User Name:** `sa`
- **Password:** оставить пустым

Нажмите **Connect**. Для просмотра таблиц откройте раздел `PUBLIC` → `TABLES`. Консоль нужна только для учебной проверки; основная работа с БД выполняется кодом через JPA и репозитории.

## Основные URL приложения

| Метод | URL | Что делает |
|---|---|---|
| GET | `/api/hotels?city=Казань` | Ищет отели по городу и/или названию (`name`) |
| GET | `/api/hotels/{id}` | Возвращает один отель |
| POST | `/api/hotels` | Создаёт отель |
| PUT | `/api/hotels/{id}` | Полностью изменяет данные отеля |
| PATCH | `/api/hotels/{id}` | Меняет только переданные поля отеля |
| DELETE | `/api/hotels/{id}` | Удаляет отель, если у него нет номеров |
| GET | `/api/hotels/{id}/rooms?capacity=2&minPrice=3000&maxPrice=7000` | Ищет номера отеля по вместимости и цене |
| POST | `/api/hotels/{id}/rooms` | Создаёт номер в отеле |
| PUT | `/api/rooms/{id}` | Изменяет номер, если у него ещё нет истории бронирований |
| DELETE | `/api/rooms/{id}` | Удаляет номер только при отсутствии бронирований; иначе возвращает 409 |
| GET | `/api/rooms/available?hotelId=1&checkIn=2027-02-10&checkOut=2027-02-13&guestCount=2` | Ищет свободные номера на период |
| GET | `/api/rooms/available/cheapest?checkIn=2027-02-10&checkOut=2027-02-13&guestCount=2` | Находит самый дешёвый свободный номер |
| GET / POST | `/api/room-types` | Получает или создаёт тип номера |
| GET / POST | `/api/clients` | Получает или создаёт клиента |
| POST | `/api/bookings` | Создаёт бронирование |
| GET | `/api/bookings/{id}` | Получает бронирование и стоимость |
| GET | `/api/bookings?clientId=1&status=CONFIRMED` | Фильтрует бронирования |
| POST | `/api/bookings/{id}/confirm` | Подтверждает бронь |
| POST | `/api/bookings/{id}/cancel` | Отменяет бронь |
| GET | `/api/bookings/statistics?hotelId=1` | Возвращает количество, сумму и группировку по статусам |

Даты в API передаются в формате `YYYY-MM-DD`. В примерах указаны будущие даты; при проверке можно заменить их на любой подходящий будущий период.

## Примеры HTTP-запросов

Запросы ниже можно отправить через встроенный HTTP Client IDE, Postman или curl. Идентификаторы в примерах нужно заменить на актуальные значения из ответов API.

**1. Создать тип номера**

```http
POST http://localhost:8080/api/room-types
Content-Type: application/json

{
  "name": "Премиум",
  "description": "Просторный номер с зоной отдыха"
}
```

**2. Создать клиента**

```http
POST http://localhost:8080/api/clients
Content-Type: application/json

{
  "fullName": "Иван Петров",
  "email": "ivan.petrov@example.com"
}
```

**3. Создать отель**

```http
POST http://localhost:8080/api/hotels
Content-Type: application/json

{
  "name": "Quiet Garden",
  "city": "Казань",
  "address": "Улица Примерная, 10"
}
```

**4. Добавить в него номер** (подставьте `hotelId` и `roomTypeId` из своих ответов)

```http
POST http://localhost:8080/api/hotels/1/rooms
Content-Type: application/json

{
  "hotelId": 1,
  "number": "401",
  "roomTypeId": 1,
  "capacity": 2,
  "pricePerNight": 4500.00
}
```

**5. Найти свободные номера**

```http
GET http://localhost:8080/api/rooms/available?checkIn=2027-02-10&checkOut=2027-02-13&guestCount=2
```

**6. Создать бронирование** (подставьте существующие `clientId` и `roomId`; даты должны быть в будущем)

```http
POST http://localhost:8080/api/bookings
Content-Type: application/json

{
  "clientId": 1,
  "roomId": 1,
  "checkIn": "2027-02-10",
  "checkOut": "2027-02-13",
  "guestCount": 2
}
```

Приложение вернёт ID бронирования, число ночей, цену за ночь, общую стоимость и статус `CREATED`. После этого выполните `POST /api/bookings/{id}/confirm` или `POST /api/bookings/{id}/cancel`.


## Где что находится в коде

- `controller/` — HTTP-маршруты и статусы ответов.
- `service/` — правила поиска, цены, проверки дат и состояния бронирования.
- `repository/` — интерфейсы Spring Data JPA для хранения данных.
- `model/entity/` — сущности и объектное поведение (`Booking.calculateTotal`, `Booking.overlaps`, `Booking.confirm`, `Booking.cancel`, `Room.canAccommodate`).
- `model/dto/` — JSON-запросы и ответы API.
- `exception/ApiExceptionHandler.java` — перевод ошибок в JSON и HTTP-коды.
- `config/DemoDataLoader.java` — начальные данные для демонстрации.
- `src/main/resources/static/` — HTML, CSS и JavaScript интерфейса.
- `src/test/` — модульные тесты бизнес-методов бронирования.

## Бизнес-правила

- выезд должен быть позже заезда, дата заезда не может быть в прошлом;
- число гостей должно помещаться в выбранный номер;
- один номер нельзя забронировать на пересекающиеся даты;
- стоимость = число ночей × сохранённая цена за ночь;
- подтвердить можно только бронирование в статусе `CREATED`;
- отменить можно `CREATED` или `CONFIRMED`, но нельзя `COMPLETED` или уже отменённое бронирование;
- отель с номерами удалить нельзя, пока номера не будут удалены.

Ошибки возвращаются в JSON, например:

```json
{
  "error": "BUSINESS_RULE_VIOLATION",
  "message": "Этот номер уже занят на выбранные даты",
  "timestamp": "2026-10-23T12:00:00"
}
```