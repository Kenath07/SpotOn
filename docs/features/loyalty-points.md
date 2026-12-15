# Feature: Loyalty Points

Branch `feature/loyalty-points`, created from `dev`.

This branch covers loyalty points for customers and the Loyalty Manager.
It starts from `dev`, so the full working application code is present.

## What it does

- Earn and store loyalty points for customers.
- Let the Loyalty Manager award points to a customer.
- Show the customer's points balance on the client side.
- Show top bookers and the points history.
- Use points at checkout (5 points = LKR 1).
- Download PDF reports: daily, weekly, monthly, yearly and all.

## Main code files

- `src/main/java/com/SpotOn/controller/LoyaltyManagerController.java`
- `src/main/java/com/SpotOn/service/LoyaltyManagerService.java`
- `src/main/java/com/SpotOn/service/LoyaltyPdfService.java`
- `src/main/java/com/SpotOn/model/LoyaltyPoints.java`
- `src/main/java/com/SpotOn/repository/LoyaltyPointsRepository.java`

## Pages

- `src/main/resources/templates/admin/loyalty-manager/dashboard.html`
- `src/main/resources/templates/admin/loyalty-manager/top-bookers.html`
- `src/main/resources/templates/admin/loyalty-manager/points-tracking.html`
- Loyalty points box on `src/main/resources/templates/client/checkout.html`

## Endpoints

- `GET /admin/loyalty-manager/dashboard-page`, `/top-bookers`, `/points-tracking`
- `GET /admin/loyalty-manager/api/top-bookers`, `/api/user-loyalty/{userId}`
- `POST /admin/loyalty-manager/api/award-points`
- `GET /admin/loyalty-manager/top-bookers/pdf/{period}`, `/points-tracking/pdf/{period}`
- `GET /api/client/loyalty-points`
- `POST /api/client/use-loyalty-points`

## How to test

1. Log in at `/admin/login` as `loym` / `loym123`.
2. Award points to a customer and download a PDF report.
