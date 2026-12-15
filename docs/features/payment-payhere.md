# Feature: Payment and PayHere

Branch `feature/payment-payhere`, created from `dev`.

This branch covers checkout, online payment through PayHere and cash collection.
It starts from `dev`, so the full working application code is present.

## What it does

- Create a payment for a reservation and show the checkout page.
- Pay online with PayHere sandbox (card). The request is signed with MD5.
- Confirm payment from the signed PayHere return and the signed server webhook.
- Reject bad signatures, forged returns and webhook replays.
- Pay in cash. The Cash Collection Manager marks cash payments as paid or unpaid.
- Apply a discount coupon or loyalty points at checkout.
- Show the payment success or failure page and download the receipt PDF.
- Send a payment confirmation email when mail settings are present.

## Main code files

- `src/main/java/com/SpotOn/controller/PaymentController.java`
- `src/main/java/com/SpotOn/controller/CashCollectionController.java`
- `src/main/java/com/SpotOn/model/Payment.java`
- `src/main/java/com/SpotOn/repository/PaymentRepository.java`
- `src/main/java/com/SpotOn/service/PaymentService.java`
- `src/main/java/com/SpotOn/service/PayHereService.java`
- `src/main/java/com/SpotOn/service/PaymentPdfService.java`
- `src/main/java/com/SpotOn/dto/PayHerePaymentRequestDTO.java`, `PayHereWebhookResponseDTO.java`

## Pages

- `src/main/resources/templates/client/checkout.html`
- `src/main/resources/templates/client/payment-success.html`
- `src/main/resources/templates/client/payment-failure.html`
- `src/main/resources/templates/admin/cash-collection/` (dashboard, pending, history)
- `src/main/resources/static/css/checkout-page.css`, `payment-success.css`, `payment-failure.css`

## Endpoints

- `GET /payment/checkout/{reservationId}`
- `POST /payment/process`, `/payment/validate-discount`, `/payment/payhere/initiate`
- `GET /payment/success/{paymentId}`, `/payment/failure/{paymentId}`, `/payment/receipt/{id}`
- `POST /payment/payhere/webhook`
- `GET /payment/payhere/return`, `/payment/payhere/cancel`
- `POST /admin/cash-collection/mark-paid/{paymentId}`, `/mark-unpaid/{paymentId}`

## Screenshots

![Payment checkout](../screenshots/05-checkout.png)

![Payment success](../screenshots/06-payment-success.png)

## How to test

1. Log in as `nimal` / `password123`. Open a pending reservation and the checkout page.
2. Click **Pay Now with PayHere** and use sandbox card `4916217501611292`, expiry `12/30`, CVV `123`.
3. Log in at `/admin/login` as `cashm` / `cashm123` and mark a cash payment as paid.
