# Feature: Admin Login and Manager Security

Branch `feature/admin-security`, created from `dev`.

This branch covers manager login, role based access and the admin security check.
It starts from `dev`, so the full working application code is present.

## What it does

- Manager login at `/admin/login` using accounts in the `users` table with BCrypt passwords.
- Redirect each manager role to its own dashboard:
  - Lot Manager, Slot Manager, Reservation Manager, Finance Manager, Support Manager, Vehicle Manager, Loyalty Manager, Cash Collection Manager.
- Store `isAdmin`, `adminRole` and `adminUserId` in the session.
- `AdminAuthInterceptor` blocks `/admin/**` and `/api/admin/**` when there is no manager session.
  - Admin pages redirect to `/admin/login`.
  - Admin APIs return HTTP 401 JSON.
- Seed demo customers, managers, lots, slots, pricing, coupons, reservations, payments, loyalty points, feedback and inquiries on an empty database.

## Main code files

- `src/main/java/com/SpotOn/controller/AdminController.java`
- `src/main/java/com/SpotOn/config/AdminAuthInterceptor.java`
- `src/main/java/com/SpotOn/config/WebConfig.java`
- `src/main/java/com/SpotOn/config/DataSeeder.java`
- `src/main/java/com/SpotOn/service/AdminService.java`
- `src/main/java/com/SpotOn/config/SecurityConfig.java`

## Pages

- `src/main/resources/templates/admin/login.html`
- `src/main/resources/static/css/admin-login.css`

## Endpoints

- `GET /admin/login`
- `POST /admin/authenticate`
- `GET /admin/logout`
- All `/admin/**` pages and `/api/admin/**` APIs (manager session required)

## Screenshots

![Manager login](../screenshots/07-admin-login.png)

## How to test

1. Open `/admin/login` and log in as `lotm` / `lotm123`. It opens the Lot Manager dashboard.
2. Open `/api/admin/reservation-manager/dashboard` without a manager session. It returns HTTP 401.
3. Open `/admin/finance-manager/dashboard` without a manager session. It redirects to `/admin/login`.
