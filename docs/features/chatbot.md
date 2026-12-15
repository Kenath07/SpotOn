# Feature: Chatbot Assistant

Branch `feature/chatbot`, created from `dev`.

This branch covers the SpotOn chatbot widget shown on client pages.
It starts from `dev`, so the full working application code is present.

## What it does

- Floating chatbot button on the client pages.
- Answer common parking questions (booking, payment, QR entry and exit, refunds, support).
- Search the FAQ list.
- Save the chat history for the logged-in user.

## Main code files

- `src/main/java/com/SpotOn/controller/ChatbotController.java`
- `src/main/java/com/SpotOn/service/ChatbotService.java`
- `src/main/java/com/SpotOn/model/ChatbotMessage.java`
- `src/main/java/com/SpotOn/repository/ChatbotMessageRepository.java`

## Pages and scripts

- `src/main/resources/templates/client/fragments/chatbot.html`
- `src/main/resources/static/js/chatbot.js`
- `src/main/resources/static/css/chatbot.css`

## Endpoints

- `POST /api/chatbot/message`
- `GET /api/chatbot/history`
- `GET /api/chatbot/faq`
- `GET /api/chatbot/search`

## How to test

1. Log in as `kasun` / `password123`.
2. Click the chat button at the bottom right and ask "How do I book a slot?".
