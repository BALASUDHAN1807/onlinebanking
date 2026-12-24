# KDBank

An online banking web app built with Java 17, Jakarta Servlets, JSP and MySQL (or Postgres). Customers open accounts, log in with a password and a one-time code, deposit, withdraw, pay other people, and download statements.

**Live demo: https://kdbank-demo.vercel.app** (register with made-up details; the login code is shown on the page, and the first visit can take a few seconds to wake up)

It is a student project. It handles no real money and is not a real bank.

![Dashboard with accounts, recent transactions and the transfer form](docs/dashboard.png)

## Features

- **Dashboard:** savings and current accounts, recent transactions, deposit, withdraw and transfer
- **Payments:** transfers to any KDBank account number, a saved payee or your own accounts, with a daily limit of ₹1,00,000 per account
- **Statements:** any date range, on screen or as PDF or CSV
- **Profile:** change email or password, and see recent security activity
- **Staff page:** freeze accounts, unlock logins, read the audit log

## Run it

### With Docker

```
docker compose up --build
```

Open http://localhost:8080/kdbank and log in with one of the sample customers below.

### With Maven

You need JDK 17 or newer, Maven, and MySQL 8.0.16 or newer.

1. Create the database. In MySQL Workbench, open and run `database/schema.sql`, then `database/demo-data.sql` if you want the sample customers. If you have the version 1 database, run `DROP DATABASE kdbank;` first, which deletes its data.
2. Copy `kdbank.properties.example` to `kdbank.properties` and enter your MySQL username and password. Git ignores this file.
3. Start the app from the project folder:

   ```
   mvn jetty:run
   ```

4. Open http://localhost:8080/kdbank

### Sample customers

| Username | Password | Role |
|---|---|---|
| `john` | `Passbook-2026` | Customer |
| `priya` | `Passbook-2026` | Customer |
| `staff` | `Passbook-2026` | Staff |

In demo mode (`KDBANK_DEMO_MODE=true`) the login code is shown on the page. To send real SMS codes, turn demo mode off and fill in the Twilio or Textbelt settings.

To make one of your own users staff: `UPDATE users SET role = 'ADMIN' WHERE username = 'yourname';`

## Put it online

The Dockerfile runs on any host that takes containers, including Vercel. It needs a MySQL or Postgres database. On Vercel, the simplest is Neon Postgres from the project's Storage tab. Set these on the host:

| Setting | Value |
|---|---|
| `KDBANK_DB_URL`, `KDBANK_DB_USER`, `KDBANK_DB_PASSWORD` | Your database. Not needed with Neon on Vercel, which sets its own `PG*` values that the app reads |
| `KDBANK_DB_SETUP` | `true`, to create the tables on the first start |
| `KDBANK_COOKIE_SECURE` | `true` |
| `KDBANK_DEMO_MODE` | `true` shows login codes on the page. Use `false` with an SMS provider for anything real |
| `PORT` | `8080` |

In Docker, logins are kept in the database instead of memory, so the host can start and stop copies of the app freely. Never load `demo-data.sql` online, because its staff password is public.

## Security

| Risk | What the app does |
|---|---|
| Using someone else's account | Every action checks in `BankService` that the account belongs to the logged-in customer |
| Overdrawing with simultaneous requests | The account row is locked (`SELECT ... FOR UPDATE`) while money moves, and the database refuses negative balances |
| Paying twice by double-clicking | Each form carries a one-time id that the database accepts only once |
| Negative or malformed amounts | Only positive amounts with up to two decimals are read |
| Stolen passwords | Salted PBKDF2-SHA256 with 600,000 rounds, plus a one-time code |
| Guessing passwords or codes | Five wrong attempts lock login for 15 minutes, even when many guesses arrive at once. Codes expire after 5 minutes and work once |
| Session hijacking | New session at login, HttpOnly cookies, 10-minute timeout, and a password change logs out other devices |
| Forged forms (CSRF) | Every form needs a secret token |
| Script injection (XSS) | Pages escape customer text, and a Content Security Policy blocks inline scripts |
| SQL injection | Prepared statements only |

Not covered: the app has no request limit per IP address, and anyone who knows a username can lock that login for 15 minutes by guessing wrong five times. Use HTTPS, and set `KDBANK_COOKIE_SECURE=true`, if you put it online.

## How the code is organised

```
database/                     schemas and sample data
docker/                       Tomcat settings for Docker and the cloud
scripts/smoke_test.py         uses the running app like a browser, then attacks it
src/main/java/com/kdbank/
  config/                     settings, connection pool, start-up
  model/                      User, Account, Transaction, Payee
  dao/                        SQL
  service/                    banking and login rules
  web/                        pages, and filters for login, CSRF and headers
  util/                       money, passwords, account numbers
src/main/webapp/
  WEB-INF/views/              JSP pages
  static/                     CSS and JavaScript
src/test/java/                JUnit tests
```

## Tests

`mvn test` runs the tests that need no database. To include the database tests, make a separate database called `kdbank_test` from the same schema, then set `KDBANK_TEST_DB=true` and point `KDBANK_DB_URL` at it.

GitHub Actions runs all of them on every push, then starts the app with Jetty, with Docker, and as two copies sharing a Postgres database, and runs `scripts/smoke_test.py` against each. A second workflow scans the code with CodeQL and the libraries with OSV-Scanner on every push and every Monday.
