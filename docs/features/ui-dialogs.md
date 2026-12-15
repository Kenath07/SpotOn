# Feature: Custom Dialogs and Messages

Branch `feature/ui-dialogs`, created from `dev`.

This branch covers the shared message boxes and the page layout pieces used by all pages.
It starts from `dev`, so the full working application code is present.

## What it does

- Replace browser `alert` and `confirm` pop-ups with an in-page toast and dialog.
- Show success, error, warning and info messages in a consistent style.
- Confirm dangerous actions (cancel booking, delete a lot, delete a coupon) with a custom dialog.
- Shared navbar, footer, styles and chatbot layout for the client pages.

## Main code files

- `src/main/resources/static/js/ui-dialogs.js`

## Shared pages

- `src/main/resources/templates/client/fragments/navbar.html`
- `src/main/resources/templates/client/fragments/footer.html`
- `src/main/resources/templates/client/fragments/styles.html`
- `src/main/resources/static/animations/hasahar.json` (landing page animation)

## How to test

1. Try a wrong login and an empty form. A toast or dialog shows the message.
2. Cancel a reservation. A custom confirm dialog opens instead of a browser pop-up.
