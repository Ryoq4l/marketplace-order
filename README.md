# marketplace-order

Сервис заказов маркетплейса скинов CS. Оформляет покупки лотов, продажу предметов системе, пакетные покупки и хранит историю сделок, оркестрируя вызовы `marketplace-catalog` и `marketplace-wallet` через Feign.

## Эндпоинты (`OrderController`, `/orders`)

| Метод | Путь | Описание |
|---|---|---|
| POST | `/orders/buy` | Покупка лота (сверка `buyerId` с JWT) |
| POST | `/orders/sell` | Продажа предмета системе |
| POST | `/orders/buy-multiple` | Пакетная покупка по списку UUID лотов |
| GET | `/orders/history` | История сделок пользователя (до 50, новые сверху) |

Все эндпоинты требуют JWT. Через Gateway доступны как `/api/v1/orders/**` (`StripPrefix=2`).

## Бизнес-логика (`OrderService`)

### `buy`
1. Получить лот из каталога, проверить статус `AVAILABLE`.
2. Создать заказ `COMPLETED` со снимком предмета (`itemName`, `itemImage`, `itemRarity`, `skinId`, `listingId`).
3. Зарезервировать и пометить лот проданным.
4. Списать деньги через `walletClient.withdraw` (ошибка логируется).

### `sell`
1. Вызвать `catalogClient.sellToSystem` — получить цену выкупа.
2. Загрузить информацию о предмете и сохранить снимок в заказе.
3. Зачислить деньги продавцу через `walletClient.deposit` (ошибка логируется).

### `buyMultiple`
Проверяет каждый лот, создаёт заказы, резервирует и продаёт лоты, затем одним `withdraw` списывает суммарную стоимость. Пустой список обрабатывается без вызова кошелька.

### `getHistory`
Возвращает последние 50 заказов, где пользователь — покупатель (`role=BUY`) или продавец (`role=SELL`). Для старых заказов без снимка предмет подтягивается из каталога по `listingId` или `skinId`.

## Сущность `Order` (`orders`)

Поля: `id`, `sellerId`, `buyerId`, `listingId`, `price`, `skinId`, `status`, `itemName`, `itemImage`, `itemRarity`, `createdAt`, `updatedAt`. Фактически заказы создаются в статусе `COMPLETED`.

## Feign-клиенты

- `CatalogClient` → `marketplace-catalog`: `GET /items/{id}`, `POST /items/{id}/reserve`, `POST /items/{id}/sold`, `POST /items/sell-to-system`, `GET /items/user-item/{id}`, `GET /items/skin/{id}`.
- `WalletClient` → `marketplace-wallet`: `POST /user/deposit`, `POST /user/withdraw`.

`FeignConfig` пробрасывает `Authorization` и `Cookie` из входящего запроса.

## Конфигурация

| Параметр | Значение |
|---|---|
| `server.port` | `8084` |
| БД | `${DB_NAME:order_db}` на `${DB_HOST:localhost}:${DB_PORT:3306}` |
| `jwt.secret` | `${JWT_SECRET}` |
| Eureka | `${EUREKA_HOST:localhost}:${EUREKA_PORT:8761}` |
| Feign | `connectTimeout`/`readTimeout` 5000 мс |
| `app.mock-seller-id` | `00000000-0000-0000-0000-000000000001` |

## Безопасность

Stateless, JWT-фильтр, principal = `userId`. Публично открыты только Swagger-ресурсы.

## Запуск

```bash
mvn spring-boot:run
```

В Docker (из `marketplace-infra`):

```bash
docker compose up --build order
```
