# Banking Project

A Java 21 REST API prototype for basic banking operations. It uses Spring Boot,
Maven, Spring Data JPA, and an embedded H2 database.

> This is a learning prototype, not production banking software. It does not
> include authentication, authorization, audit-grade controls, or production
> database configuration.

## Requirements

- Java 21 or later
- Maven 3.9 or later

## Run

```bash
mvn spring-boot:run
```

By default, the application stores data in the local `./data/bankingdb` H2
database. The database console is available at
<http://localhost:8080/h2-console> with JDBC URL `jdbc:h2:file:./data/bankingdb`.

Run the unit tests with:

```bash
mvn test
```

## API

All endpoints are under `/api`.

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/accounts` | Create an account with a zero balance |
| `GET` | `/accounts/{accountId}` | Get account details and balance |
| `POST` | `/accounts/{accountId}/deposits` | Deposit a positive amount |
| `POST` | `/accounts/{accountId}/withdrawals` | Withdraw if the balance is sufficient |
| `POST` | `/accounts/{accountId}/transfers` | Transfer to another account |
| `GET` | `/accounts/{accountId}/transactions` | List account transactions, newest first |
| `POST` | `/payments` | Make an account-to-account payment |

Create an account:

```bash
curl -X POST http://localhost:8080/api/accounts \
  -H 'Content-Type: application/json' \
  -d '{"ownerName":"Alex Morgan"}'
```

Deposit or withdraw:

```bash
curl -X POST http://localhost:8080/api/accounts/ACCOUNT_ID/deposits \
  -H 'Content-Type: application/json' \
  -d '{"amount":25.00}'
```

Transfer between accounts:

```bash
curl -X POST http://localhost:8080/api/accounts/SOURCE_ACCOUNT_ID/transfers \
  -H 'Content-Type: application/json' \
  -d '{"targetAccountId":"TARGET_ACCOUNT_ID","amount":10.00}'
```

Make a payment:

```bash
curl -X POST http://localhost:8080/api/payments \
  -H 'Content-Type: application/json' \
  -d '{"sourceAccountId":"SOURCE_ACCOUNT_ID","targetAccountId":"TARGET_ACCOUNT_ID","amount":10.00}'
```

Payments use the same atomic account-balance and transaction update as
transfers. A successful response includes the persisted transaction ID and
`COMPLETED` status.

Money values use decimal arithmetic with two fractional digits. Invalid
requests return a `4xx` response with a problem-details JSON body. Account
balances and their transaction records are updated in the same database
transaction.
