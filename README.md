# Banking Project API

A Java 21 Spring Boot REST API for learning how authentication, account ownership,
transaction persistence, and a separate Angular client fit together. It uses
Spring Data JPA and a local H2 database.

> **Learning prototype only.** This is not production banking software. It has
> no bank/payment-provider integration, fraud controls, MFA, or production
> operational controls. ACH and P2P operations are simulations and do not move
> real money.

## Requirements

- Java 21 or later
- Maven 3.9 or later

## Run the backend

```bash
mvn spring-boot:run
```

The API listens on <http://localhost:8080>. H2 stores data in
`./data/bankingdb`; the console is disabled by default.

Run the backend tests with:

```bash
mvn test
```

## Authentication and account ownership

The app allows the **first registration only**. Passwords are BCrypt-hashed;
registration after the first user receives `409 Conflict`. Existing accounts
from the unauthenticated prototype are assigned to that first user at signup.
Every account and transaction query is scoped to the signed-in user.

The browser client uses an HTTP-only session cookie and the CSRF token endpoint.
The Angular development server proxies `/api` requests to this backend, so
cookies remain same-origin during local development.

## API

All endpoints are under `/api`.

| Method | Path                                 | Description                              |
| ------ | ------------------------------------ | ---------------------------------------- |
| `GET`  | `/auth/csrf`                         | Obtain a CSRF token before POST requests |
| `POST` | `/auth/register`                     | Register the first user only             |
| `POST` | `/auth/login`                        | Start an authenticated session           |
| `GET`  | `/auth/me`                           | Get the signed-in username               |
| `POST` | `/auth/logout`                       | End the session                          |
| `GET`  | `/accounts`                          | List the signed-in user's accounts       |
| `POST` | `/accounts`                          | Create an owned account                  |
| `GET`  | `/accounts/{accountId}`              | View an owned account                    |
| `POST` | `/accounts/{accountId}/deposits`     | Record a demo deposit                    |
| `POST` | `/accounts/{accountId}/withdrawals`  | Withdraw if the balance is sufficient    |
| `POST` | `/accounts/{accountId}/transfers`    | Transfer between owned accounts          |
| `GET`  | `/accounts/{accountId}/transactions` | List account transactions, newest first  |
| `POST` | `/payments`                          | Submit an A2A transfer or ACH/P2P demo   |

Register and sign in:

```bash
curl -c cookies.txt -b cookies.txt http://localhost:8080/api/auth/csrf
# Use the returned token as the X-XSRF-TOKEN header and the XSRF-TOKEN cookie
# for POST requests.
```

Create an account after signing in:

```json
{ "ownerName": "Everyday checking" }
```

Payment requests use a `type` of `A2A`, `ACH`, or `P2P`. A2A requires an owned
`targetAccountId`; ACH and P2P require a human-readable `recipient` label. The
latter two return `SIMULATED`, debit the local demo balance, and do not connect
to or transfer funds through an external payment rail.

Amounts use decimal arithmetic with two fractional digits. Invalid requests
return a `4xx` response with a problem-details JSON body. Account balances and
transaction records are updated in the same database transaction.

## Frontend

The Angular client is a separate project/repository. From its directory, run
`npm install` once and `npm start`; see its README for the complete browser
workflow and project map.
