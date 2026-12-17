# SpotOn — Smart Parking Management System

SpotOn is a web-based parking management system. It connects **customers** who need a parking space with **managers** who run parking lots, slots, prices, payments and customer support. The system is built with Spring Boot 3.2.3 and Java 17, uses MySQL 8 for storage and Thymeleaf for the web pages.

The project was built for **IT2150: IT Project — Assignment 04 (Final Presentation)** at SLIIT.

---

## Quick demo video (1 minute)

[![SpotOn demo video — book, pay, QR ticket, manager dashboard](docs/demo/spoton-demo.gif)](docs/demo/spoton-demo.mp4)

▶ **[Watch the demo video (MP4, 1 minute, 1280×720)](docs/demo/spoton-demo.mp4)**

What the video shows: customer sign in → pick a free slot → book the slot → QR parking ticket → checkout and PayHere payment → payment success and receipt → paid reservation → manager sign in → Lot Manager dashboard → manage parking lots.

Note: PayHere sandbox keys are not set in the demo environment, so the payment step was completed through the app's own payment endpoint (same session). The PayHere gateway redirect is shown for a moment before the payment success page.

---

## 1. What the system does

### Customer side

- **Register and login.** New customers create an account with a username, email, password, name and phone number. Passwords are stored with BCrypt hashing.
- **Manage vehicles.** A customer can add cars, bikes, vans and jeeps with license plate, brand, model, colour and year. License plates are checked for duplicates.
- **Find a parking slot.** The customer views parking lots, sees the slots by section (Block A, Block B, VIP), and sees which slots are free.
- **Book a slot.** The customer picks a slot, a vehicle and a start and end time. The slot is held for the booking and the estimated price is calculated from the lot pricing.
- **Pay.** The customer pays in one of three ways:
  - **PayHere** (sandbox card payment). Payment details are sent to PayHere with an MD5 signature. The result comes back by a signed return and a signed webhook (server-to-server call).
  - **Card or other methods** through the payment page.
  - **Cash** at the parking lot. The Cash Collection Manager marks the payment as paid.
- **QR entry and exit.** Every confirmed reservation gets a QR code. The guard scans it at entry (`START`) and at exit (`END`).
- **Early-exit refund.** The customer pays the estimated cost first. At exit, the system charges only the hours used and records the rest as a refund.
- **Coupons.** The customer can apply a discount coupon (percentage or fixed amount) at checkout if the order meets the minimum amount.
- **Loyalty points.** The customer earns points on bookings and can see the balance.
- **Feedback and support.** The customer sends feedback for a completed reservation and creates support inquiries (ticket number, category, priority). The Support Manager replies.
- **Chatbot.** A simple rule-based chatbot answers common questions and searches the FAQ.
- **PDF documents.** The customer can download a reservation PDF and a payment receipt PDF.

### Manager side

Managers log in at `/admin/login`. The system has **8 manager roles**:

| Role | What the manager does |
|---|---|
| Lot Manager | Create, edit and delete parking lots. View lots and slots. Download lot and slot PDF reports. |
| Slot Manager | Create and manage parking slots for each lot. View slot status. |
| Reservation Manager | See all reservations. Book a slot for a customer, confirm or cancel a reservation. Clean up expired slot holds. |
| Finance Manager | Set lot pricing (normal and VIP). Create, edit, enable and delete discount coupons. See payment history. |
| Support Manager | Read customer feedback and inquiries. Reply to inquiries. Change inquiry status and priority. |
| Vehicle Manager | See all vehicles registered in the system. |
| Loyalty Manager | Award loyalty points. See top bookers and the points history. Download PDF reports (daily, weekly, monthly, yearly, all). |
| Cash Collection Manager | See pending cash payments, mark them paid or unpaid, and see payment history. |

Each manager has a dashboard with summary numbers. Most manager pages have PDF export (single record, daily, weekly, monthly, date range or all).

### Background jobs

A scheduled service runs in the background:

- Every 5 minutes: release expired slot holds.
- Every 10 minutes: mark confirmed reservations that were not started as `NO_SHOW`.
- Every hour and every day at 2:00 AM: general cleanup of old records.

---

## 2. Screenshots — step by step walkthrough

All screenshots are from a running copy of the app with a fresh demo database.

### Step 1 — Landing page

Open `http://localhost:8080/`. The public page shows the features, the four-step process and the sign-in button.

![Landing page](docs/screenshots/01-landing-page.png)

### Step 2 — Customer login

Click **SIGN IN**. The login dialog opens. Use a demo customer, for example `nimal` / `password123`.

![Customer login](docs/screenshots/02-login.png)

### Step 3 — Customer dashboard

After login, the customer dashboard shows free slots, VIP slots, active lots and the parking layout.

![Customer dashboard](docs/screenshots/03-customer-dashboard.png)

### Step 4 — Reservations and QR ticket

Open **Reservations**. Each booking shows the slot, vehicle, time, cost, status and a QR code for entry and exit.

![Reservations and QR ticket](docs/screenshots/04-reservations.png)

### Step 5 — Payment checkout

Open the payment link for a reserved slot. The checkout page shows the reservation, the amount, the discount coupon box, loyalty points and the **Pay Now with PayHere** button. Sandbox test card numbers are shown on the page.

![Payment checkout](docs/screenshots/05-checkout.png)

### Step 6 — Payment success

After a successful payment, the success page shows the receipt, the transaction ID and the reservation details. The customer can download the receipt PDF from here.

![Payment success](docs/screenshots/06-payment-success.png)

### Step 7 — Manager login

Managers use a separate login page at `/admin/login`.

![Manager login](docs/screenshots/07-admin-login.png)

Demo managers: `lotm` / `lotm123`, `slotm` / `slotm123`, `resm` / `resm123`, `finm` / `finm123`, `supm` / `supm123`, `vehm` / `vehm123`, `loym` / `loym123`, `cashm` / `cashm123`.

### Step 8 — Manager dashboard

After login, the manager sees the dashboard for the role. Example: the Lot Manager dashboard with lots, capacity and quick actions.

![Lot Manager dashboard](docs/screenshots/08-manager-dashboard.png)

### Step 9 — Finance Manager: lot pricing

The Finance Manager sets normal and VIP hourly rates, manages discount coupons and views the payment history.

![Finance Manager pricing](docs/screenshots/09-finance-pricing.png)

---

## 3. Technology stack

| Layer | Tool |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.2.3 (Web, MVC) |
| Security | Spring Security, custom session login, BCrypt, `AdminAuthInterceptor` for `/admin/**` and `/api/admin/**` |
| Database | MySQL 8, Spring Data JPA (Hibernate) |
| View | Thymeleaf templates (54 pages), HTML, CSS, JavaScript |
| Payments | PayHere sandbox (card) and cash payments |
| QR codes | ZXing 3.5.2 |
| PDF export | iText 7 |
| Email | Spring Mail (Gmail SMTP) |
| Tests | JUnit 5, Mockito, Spring Boot Test, MockMvc |
| Build | Maven |

---

## 4. Architecture

The code follows a layered structure under `src/main/java/com/SpotOn`:

```
com.SpotOn
├── config/       Security, CORS, admin interceptor, demo data seeder
├── controller/   Web pages and REST endpoints (18 controllers)
├── service/      Business logic, PDF services, PayHere, email, scheduled jobs
├── repository/   Spring Data JPA repositories
├── model/        JPA entities (User, Vehicle/Car/Bike/Van/Jeep, ParkingLot,
│                 ParkingSlot, Reservation, Payment, DiscountCoupon,
│                 LoyaltyPoints, Feedback, Inquiry, ChatbotMessage, LotPricing)
├── dto/          Request and response objects
└── util/         QR code generator
```

- Controllers return **plain maps or DTOs**, never JPA entities, so lazy-loading errors do not appear as HTTP 500.
- The same `User` table stores customers and managers; the `role` field decides what a user can access.
- A manager page or admin API without a manager session is blocked. Pages redirect to `/admin/login`; APIs return HTTP 401 JSON.
- Secrets (database password, PayHere keys, Gmail password) are read from environment variables. No secrets are stored in the code.

---

## 5. How to run the project

### Requirements

- Java 17
- Maven 3.9+
- MySQL 8

### Steps

1. Create the database or let the app create it:

   ```sql
   CREATE DATABASE spoton_db;
   ```

2. Build the jar:

   ```bash
   mvn clean package -DskipTests
   ```

3. Set the environment variables (names are in `.env.example`):

   ```bash
   export DB_PASSWORD='your-mysql-password'
   java -jar target/spoton.jar
   ```

   The app starts on port 8080. On the first start with an empty database, it creates the tables and demo data automatically.

4. Open `http://localhost:8080` in a browser. Health check: `http://localhost:8080/actuator/health` returns `{"status":"UP"}`.

### Main environment variables

| Variable | Meaning |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | MySQL connection |
| `SERVER_PORT` or `PORT` | Port to listen on (default 8080) |
| `PAYHERE_MERCHANT_ID`, `PAYHERE_APP_ID`, `PAYHERE_APP_SECRET`, `PAYHERE_MERCHANT_SECRET` | PayHere keys |
| `PAYHERE_SANDBOX` | `true` for test cards, `false` for real money |
| `PAYHERE_BASE_URL`, `APP_URL` | Public address of the deployed app |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | Gmail SMTP login |
| `SHOW_SQL`, `THYMELEAF_CACHE` | Set to `false` / `true` on a server |

For deployment (jar host, Docker, VPS), see [DEPLOY.md](DEPLOY.md).

---

## 6. Demo logins

On a fresh database the app seeds these accounts:

**Customers** (password `password123`):

- `kasun`, `nimal`, `amara`

**Managers** (password = username + `123`):

- `lotm` — Lot Manager
- `slotm` — Slot Manager
- `resm` — Reservation Manager
- `finm` — Finance Manager
- `supm` — Support Manager
- `vehm` — Vehicle Manager
- `loym` — Loyalty Manager
- `cashm` — Cash Collection Manager

Manager login page: `/admin/login`

**PayHere sandbox test card:** `4916217501611292`, expiry `12/30`, CVV `123`.

---

## 7. Testing

The project has **30 automated tests**:

- `IntegrationFlowTest` (10 tests) starts the full Spring context and uses a real MySQL test database (`spoton_test`). It tests:
  - landing page load
  - customer register and login
  - wrong password rejection
  - manager login with a database account
  - manager login with a wrong password
  - customer account blocked from manager login
  - dashboard redirect when not logged in
  - admin login page load
  - vehicle manager pages show real vehicles
  - full booking → payment → double-charge rejection → QR start → QR end → early-exit refund flow
- `BookingFlowTest` (6 tests) tests the customer booking flow: create, list and view a booking, reserved slot rejection, another user's vehicle rejection, owner-only cancel and slot release, reschedule with cost recalculation, and temporary slot block.
- `PaymentFlowTest` (6 tests) tests checkout and owner access checks, discount coupon validation and apply, PayHere initiate and signed webhook (wrong hash, valid hash, duplicate, missing parameters, already completed), full loyalty payment without the gateway, and owner-only `/payment/process` and `/payment/retry`.
- `AdminSecurityTest` (5 tests) tests the admin area security: manager login required for pages and APIs, customer session blocked, lot manager role limits, reservation manager API and logout.
- `UserServiceTest` (3 unit tests) tests login success, wrong password and unknown user with Mockito.

Run the tests:

```bash
export DB_PASSWORD='your-mysql-password'
mvn test
```

Result: 30 tests, 0 failures, `BUILD SUCCESS`.

### Manual end-to-end checks done on a real server

- **33/33** customer flow checks passed on a fresh database: register, duplicate user rejection, wrong password rejection, vehicle add, price calculation, booking, checkout, PayHere hash, payment token return, payment success page, receipt PDF, reservation PDF, signed webhook, webhook replay block, bad signature block, forged return block, cancel, cash payment, QR validate, chatbot.
- **33/33** manager checks passed: all 8 manager logins and pages, support, loyalty and finance APIs, lot and loyalty PDFs, cash mark-paid, admin booking for a customer, QR start and end.
- **Default configuration smoke test** with only `DB_PASSWORD` set: health `UP`, home page 200, login redirect, dashboard 200, admin login 200, zero errors in the log.
- **Security check:** anonymous and customer requests to admin APIs return 401; anonymous admin pages redirect to `/admin/login`; manager requests return 200.

---

## 8. Project structure

```
├── src/main/java/com/SpotOn/   Java source code (90 files)
├── src/main/resources/
│   ├── application.properties  Configuration (env-driven)
│   ├── static/                 CSS, JS, animations
│   └── templates/              Thymeleaf pages (54 HTML files)
├── src/test/java/com/SpotOn/   Automated tests
├── docs/
│   ├── screenshots/            Step-by-step app screenshots
│   └── features/               One note per feature (code files, pages, endpoints)
├── .github/workflows/          CI: build and test on push and pull request
├── DEPLOY.md                   Deployment guide
├── Dockerfile                  Docker build (multi-stage, non-root user)
├── Procfile                    Start command for PaaS
├── .env.example                Environment variable names
├── LICENSE                     MIT license
└── pom.xml                     Maven build file
```

---

## 9. Known limitations

- Demo passwords are simple on purpose, for the assignment demo.
- Demo reservation dates are set relative to the first start. On an old local database, the scheduled job marks past reservations as `NO_SHOW`. Point `DB_URL` at a new empty database to get fresh demo data.
- Each booking holds its slot until the booking is cancelled, completed or expires. Add slots in the Slot Manager if the demo slots fill up.
- PayHere `notify_url` (webhook) needs a public address. On localhost the app uses the signed return token instead.
- Email sending needs a Gmail username and app password. Without them the app still runs, but emails are not sent.
- The PayHere merchant search API returned a server error in sandbox testing, so the app does not use it.
- There is no automated browser test. The end-to-end checks above were run manually with HTTP calls against a running server.

---

## 10. License

This project is open source under the [MIT License](LICENSE).
