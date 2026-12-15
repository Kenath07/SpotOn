# Feature: Pricing and Coupons

Branch `feature/pricing-coupons`, created from `dev`.

This branch covers lot pricing, discount coupons and the Finance Manager area.
It starts from `dev`, so the full working application code is present.

## What it does

- Set an hourly rate for each lot for regular and VIP sections.
- Create, edit, delete and list pricing rows.
- Create percentage or fixed amount coupons with a minimum amount, maximum discount, usage limit and valid dates.
- Enable or disable a coupon. Delete used coupons.
- Show the Finance Manager dashboard, reports and payment history.
- Validate a coupon and calculate the discount at checkout.

## Main code files

- `src/main/java/com/SpotOn/controller/FinanceManagerController.java`
- `src/main/java/com/SpotOn/model/LotPricing.java`
- `src/main/java/com/SpotOn/model/DiscountCoupon.java`
- `src/main/java/com/SpotOn/repository/LotPricingRepository.java`
- `src/main/java/com/SpotOn/repository/DiscountCouponRepository.java`
- `src/main/java/com/SpotOn/service/LotPricingService.java`
- `src/main/java/com/SpotOn/service/DiscountCouponService.java`
- `src/main/java/com/SpotOn/service/PaymentPdfService.java` (payment history PDF)

## Pages

- `src/main/resources/templates/admin/finance-manager/` (dashboard, pricing, create-pricing, edit-pricing, coupons, create-coupon, edit-coupon, reports, payment-history)

## Endpoints

- `GET /admin/finance-manager/pricing`, `/pricing/create`, `/pricing/edit/{id}`
- `POST /admin/finance-manager/pricing/create`, `/pricing/update/{id}`, `/pricing/delete/{id}`
- `GET /admin/finance-manager/coupons`, `/coupons/create`, `/coupons/edit/{id}`
- `POST /admin/finance-manager/coupons/create`, `/coupons/update/{id}`, `/coupons/delete/{id}`, `/coupons/delete-used`, `/coupons/toggle-status/{id}`
- `POST /payment/validate-discount`

## Screenshots

![Finance Manager lot pricing](../screenshots/09-finance-pricing.png)

## How to test

1. Log in at `/admin/login` as `finm` / `finm123`.
2. Open **Lot Pricing** and **Discount Coupons**. Try coupon `WELCOME10` at checkout with an amount above LKR 500.
