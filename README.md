# marketplace-order

Сервис заказов для маркетплейса скинов CS. Оформляет покупки лотов, продажу предметов системе и пакетные покупки, оркестрируя взаимодействие с `marketplace-catalog` и `marketplace-wallet` через Feign.

## Назначение

- Покупка лота с маркетплейса (`buy`).
- Продажа предмета системе (`sell`).
- Пакетная покупка (`buy-multiple`).
- Фиксация каждой сделки в таблице `orders`.

## Стек

- Java 21, Spring Boot 4.1.1, Spring Cloud 2025.1.3
- Spring Data JPA / Hibernate, MySQL 8.4
- Spring Security + JJWT 0.12.5
- OpenFeign (клиенты к catalog и wallet), Eureka Client
- `com.adelok:marketplace-common:1.0.1`
- Kafka — **отсутствует**

## Эндпоинты (`OrderController`, базовый путь `/orders`)

| Метод | Путь | Описание |
|---|---|---|
| POST | `/orders/buy` | Покупка лота (проверка buyerId из токена) |
| POST | `/orders/sell` | Продажа предмета системе |
| POST | `/orders/buy-multiple` | Пакетная покупка (список UUID лотов) |

Все эндпоинты требуют `Authorization: Bearer <JWT>`. Через Gateway доступны как `/api/v1/orders/**` (`StripPrefix=2`).

Чтения заказов (GET) нет — только три POST.

## Бизнес-логика (`OrderService`)

### `buy(CreateOrderRequest)`
1. `catalogClient.getListing(listingId)` — получить лот.
2. Если статус ≠ `AVAILABLE` → 409.
3. Создать `Order` со статусом `COMPLETED` (seller = системный `mock-seller-id`).
4. `catalogClient.markAsSold(...)` — пометить лот проданным.
5. `walletClient.withdraw(...)` — списать деньги у покупателя.

### `sell(SellOrderRequest)`
1. `catalogClient.sellToSystem(userItemId, sellerId)` → выкупная цена.
2. Создать `Order` `COMPLETED` (buyer = системный mock).
3. `walletClient.deposit(...)` — зачислить продавцу.

### `buyMultiple(List<UUID> listingIds, UUID buyerId)`
Для каждого лота: проверка доступности → заказ `COMPLETED` → `markAsSold`; затем один `withdraw` на суммарную цену.

> Ошибки списания/зачисления **логируются, но не откатывают сделку** (товар уже считается переданным). В закомментированном блоке `OrderService` была более полная схема с hold/reserve/refund.

## Сущность `Order` (таблица `orders`)

| Поле | Описание |
|---|---|
| `id` | UUID PK |
| `sellerId` | продавец (not null) |
| `buyerId` | покупатель |
| `listingId` | лот (nullable — при продаже системе) |
| `price` | цена (not null) |
| `skinId` | скин |
| `status` | `OrderStatus` (`CREATED`/`PAID`/`DELIVERED`/`COMPLETED`/`REFUNDED`/`PENDING_SELL`/`CANCELLED`) |
| `holdExpiresAt` | срок холда (заполняется только в старой логике) |
| `createdAt`, `updatedAt` | таймстемпы |

Фактически используется только `COMPLETED`; `PENDING_SELL` — в планировщике (см. ниже).

## Feign-клиенты

### `CatalogClient` → `marketplace-catalog`
- `GET /items/{id}` — получить лот.
- `POST /items/{id}/sold` — пометить проданным.
- `POST /items/{id}/reserve`, `POST /items/{id}/cancel` — (не используются).
- `POST /items/sell-to-system` — продажа системе, возвращает цену.

### `WalletClient` → `marketplace-wallet`
- `GET /user/{userId}`, `POST /user/{userId}/deposit|withdraw|hold|refund|release|complete`.

> ⚠️ **Нестыковка путей**: клиент зовёт `/user/{userId}/...`, а контроллер `marketplace-wallet` фактически принимает `/user/...` (userId из JWT, без сегмента `{userId}`). Вызовы order→wallet в текущем виде не совпадут по пути.

`config/FeignConfig` добавляет `RequestInterceptor`, пробрасывающий заголовок `Authorization` из входящего запроса в исходящие Feign-запросы (JWT передаётся дальше).

## Планировщик (`OrderScheduler`)

`@Scheduled(fixedRate = 60000)` — каждые 60 секунд ищет заказы `PENDING_SELL` с истёкшим `holdExpiresAt` и завершает их (`deposit` продавцу → статус `COMPLETED`).

> Сейчас заказы `PENDING_SELL` нигде не создаются и `holdExpiresAt` не заполняется — планировщик фактически работает вхолостую (задел на будущее).

## Конфигурация (`application.yaml`)

| Параметр | Значение |
|---|---|
| `server.port` | `8084` |
| БД | `${DB_NAME:order_db}` на `${DB_HOST:localhost}:${DB_PORT:3306}` |
| `jwt.secret` | `${JWT_SECRET}` |
| Eureka | `${EUREKA_HOST:localhost}:${EUREKA_PORT:8761}` |
| Feign | `connectTimeout`/`readTimeout` 5000 мс |
| `app.mock-seller-id` | `00000000-0000-0000-0000-000000000001` (системный аккаунт) |
| `app.trade-protection-minutes` | `1` |

## Безопасность

Аналогично другим сервисам: stateless, JWT-фильтр, principal = `userId`. Открыты только `/v3/api-docs/**` и `/swagger-ui/**`.

## Запуск

Локально:

```bash
mvn spring-boot:run
```

В Docker (из `marketplace-infra`):

```bash
docker compose up --build order
```

## Известные расхождения и TODO

- Нестыковка путей WalletClient ↔ WalletController (см. выше).
- Несогласованная авторизация: в `buy()` сверка `buyerId` есть (но бросает `RuntimeException` → 500 вместо 403), в `sell()` сверки `sellerId` с токеном нет.
- Ошибки платежа не откатывают сделку.
- `OrderScheduler` и статус `PENDING_SELL` — «мёртвая» логика.
- `System.out.println("DEBUG Request: ...")` в `OrderController.buy()`.
- `buyMultiple` с пустым списком упадёт на `listingIds.get(0)`.
