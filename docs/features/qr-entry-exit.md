# Feature: QR Entry, Exit and Background Jobs

Branch `feature/qr-entry-exit`, created from `dev`.

This branch covers QR code entry and exit, early-exit refunds and scheduled cleanup jobs.
It starts from `dev`, so the full working application code is present.

## What it does

- Generate a QR code for each reservation.
- Scan a QR code with the mobile API: validate, start parking and end parking.
- Start a parking session and record the actual start time.
- End a parking session, charge for the hours used and record the refund for an early exit.
- Background jobs run every 5 minutes, every 10 minutes, every hour and daily at 2:00 AM:
  - release expired slot holds
  - mark confirmed reservations that did not start as `NO_SHOW`
  - general and daily cleanup

## Main code files

- `src/main/java/com/SpotOn/controller/QRController.java`
- `src/main/java/com/SpotOn/controller/QRScannerController.java`
- `src/main/java/com/SpotOn/util/QRCodeGenerator.java`
- `src/main/java/com/SpotOn/service/ScheduledTaskService.java`

## Pages

- `src/main/resources/templates/qr-test.html` (QR test page)
- QR code shown in `src/main/resources/templates/client/reservations.html`

## Endpoints

- `GET /api/qr/reservation/{reservationId}`, `/api/qr/reservation/{reservationId}/dataurl`
- `POST /api/qr/generate`
- `GET /api/qr/health`
- `POST /api/mobile/qr/validate`, `/start`, `/end`
- `GET /api/mobile/qr/status/{qrCode}`, `/payment-details/{qrCode}`, `/health`
- `GET /qr-test`

## Screenshots

![QR ticket on the reservations page](../screenshots/04-reservations.png)

## How to test

1. Open `src/test/java/com/SpotOn/IntegrationFlowTest.java`: the booking test pays, scans start, scans end and checks the refund.
2. Show the QR code on the Reservations page and open **Full Size QR**.
