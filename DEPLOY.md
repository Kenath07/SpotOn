# SpotOn — Deploy Guide

Spring Boot 3.2.3 / Java 17 / MySQL / Thymeleaf. This file is everything you need
tomorrow. The app is ready: a single jar, port from environment, secrets from
environment, demo data created automatically on first start.

## 1. Build the jar (on your computer or on the server)

```bash
mvn clean package -DskipTests
```

Output: `target/spoton.jar` (about 71 MB). Run tests with `mvn test`
(13 tests, all pass; needs a local MySQL with database `spoton_test`).
**Before `mvn test` or `java -jar`, set `DB_PASSWORD`** (and the other
variables you need) — copy the names from `.env.example`. There are no
real secrets in the code any more.

Run locally exactly like the server (PowerShell example):

```powershell
$env:DB_PASSWORD='your-mysql-password'
java -jar target/spoton.jar
```

## 2. What the server needs

- Java 17.
- A MySQL 8 database. The app creates tables itself (`ddl-auto=update`).
  On first start with an empty database it seeds demo data automatically:
  customers `kasun`, `nimal`, `amara` (password `password123`) and managers
  `lotm`, `slotm`, `resm`, `finm`, `supm`, `vehm`, `loym`, `cashm`
  (password = username + `123`, e.g. `finm123`).

## 3. Environment variables (set these on the hosting platform)

| Variable | Meaning | Example |
|---|---|---|
| `PORT` or `SERVER_PORT` | Port the platform gives you. App uses it automatically. | `8080` |
| `DB_URL` | JDBC url of your MySQL | `jdbc:mysql://host:3306/spoton_db?createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true&useSSL=false` |
| `DB_USERNAME` | Database user | `root` |
| `DB_PASSWORD` | Database password | your password |
| `PAYHERE_BASE_URL` | **Your public https address.** PayHere sends the payment result here. | `https://spoton.example.com` |
| `APP_URL` | Same public address, used in email links. | `https://spoton.example.com` |
| `PAYHERE_SANDBOX` | `true` = sandbox (test cards). Use real PayHere keys + `false` for real money. | `true` |
| `PAYHERE_MERCHANT_ID`, `PAYHERE_APP_ID`, `PAYHERE_APP_SECRET`, `PAYHERE_MERCHANT_SECRET` | Your PayHere keys from your dashboard. No defaults in code. | — |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | Gmail SMTP credentials. No defaults in code. | — |
| `SHOW_SQL` | Set `false` on the server. | `false` |
| `THYMELEAF_CACHE` | Set `true` on the server. | `true` |

Non-secret local defaults (database host, port 8080, sandbox mode) are already
in `application.properties`. Secrets have **empty defaults** — you must set
them through the environment (see `.env.example`).

## 4. Three ways to deploy

### A. Any PaaS that runs a jar / Procfile (Railway, Render, Fly.io, Heroku-like)

1. Create the MySQL add-on/database. Copy its host, port, user, password.
2. Set the variables from section 3. `DB_URL` must be the full JDBC url.
3. Build command: `mvn clean package -DskipTests`
4. Start command (already in `Procfile`): `java -jar target/spoton.jar`
5. Health check path: `/actuator/health` → `{"status":"UP"}`

### B. Docker

The `Dockerfile` builds the jar inside the image with Maven, then runs it as a
non-root user. You do not need Maven or Java on your machine.

```bash
docker build -t spoton .
docker run -p 8080:8080 \
  -e DB_URL='jdbc:mysql://host:3306/spoton_db?createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true&useSSL=false' \
  -e DB_USERNAME=root -e DB_PASSWORD=... \
  -e PAYHERE_BASE_URL=https://your-domain \
  spoton
```

### C. A VPS/PC with Java + MySQL

1. Install Java 17 and MySQL 8. Create an empty database, e.g. `spoton_db`.
2. Copy `target/spoton.jar` to the server.
3. Run it with the variables from section 3, for example:
   `DB_URL=... DB_USERNAME=... DB_PASSWORD=... PAYHERE_BASE_URL=https://your-domain java -jar spoton.jar`
4. Put Nginx (or similar) in front for HTTPS, and forward to the app port.

## 5. PayHere after deploy

- In your PayHere dashboard, set the domain/return URL to your public address.
  The app sends PayHere these links automatically from `PAYHERE_BASE_URL`:
  - return: `/payment/payhere/return`
  - cancel: `/payment/payhere/cancel`
  - notify (webhook): `/payment/payhere/webhook`
- On a public address the webhook can reach the app, so the signed server
  confirmation works. On localhost it cannot, and the app uses the signed
  return token instead (already implemented and tested).
- Sandbox test card: `4916217501611292`, expiry `12/30`, CVV `123`.

## 6. Demo logins (after first start on an empty database)

- Customer: `kasun` / `password123`, `nimal` / `password123`, `amara` / `password123`
- Managers: `lotm/lotm123`, `slotm/slotm123`, `resm/resm123`, `finm/finm123`,
  `supm/supm123`, `vehm/vehm123`, `loym/loym123`, `cashm/cashm123`
- Manager login page: `/admin/login`

## 7. Quick check after deploy

1. Open `https://your-domain/` → landing page loads.
2. Open `https://your-domain/actuator/health` → `{"status":"UP"}`.
3. Login as `nimal` → Reservations → Pay Now → PayHere sandbox → pay with the
   test card above → you return to SpotOn with “Payment Successful!”.
4. Open the receipt PDF from the success page.

## 8. Known limits (honest list)

- Demo passwords are simple on purpose, for the assignment demo.
- The seeded reservation `RSV-1002` is set for “tomorrow” relative to the
  first start. On a fresh server it is correct again.
- Each booking holds its parking slot until the booking is cancelled,
  completed or expires. The demo has 6 slots, so a long test session can
  fill them. Add slots in the Slot Manager, or start from a fresh database.
- An old local database ages: the scheduled job marks past reservations as
  `NO_SHOW`. A fresh server seeds correct data. To reset a local demo, point
  `DB_URL` at a new empty database and start the app once.
- PayHere merchant search API returned a server error in sandbox testing, so
  the app does not use it. Confirmation uses the signed webhook/return path.
- Email needs the Gmail username and app password in `MAIL_USERNAME` /
  `MAIL_PASSWORD`. Without them emails do not send, but the app still runs.
  Note: old Gmail/PayHere secrets were once in this code. Treat them as
  exposed — change the Gmail app password and rotate PayHere secrets if
  this folder was ever shared.
