# Feature: Feedback and Support Inquiries

Branch `feature/support-feedback`, created from `dev`.

This branch covers customer feedback, support inquiries and the Support Manager area.
It starts from `dev`, so the full working application code is present.

## What it does

- Customer sends feedback for a completed reservation with a rating (1-5), a category and a comment.
- Customer creates a support inquiry with a ticket number, category and priority.
- Customer views own feedback and inquiries and downloads an inquiry PDF.
- Support Manager sees feedback statistics, feedback list and all inquiries.
- Support Manager replies to an inquiry and changes status and priority.
- Support Manager downloads feedback and inquiry PDF reports.

## Main code files

- `src/main/java/com/SpotOn/controller/SupportManagerController.java`
- `src/main/java/com/SpotOn/service/FeedbackService.java`
- `src/main/java/com/SpotOn/service/InquiryService.java`
- `src/main/java/com/SpotOn/service/FeedbackPdfService.java`
- `src/main/java/com/SpotOn/service/InquiryPdfService.java`
- `src/main/java/com/SpotOn/model/Feedback.java`, `Inquiry.java`
- `src/main/java/com/SpotOn/repository/FeedbackRepository.java`, `InquiryRepository.java`
- `src/main/java/com/SpotOn/dto/FeedbackDTO.java`, `FeedbackResponseDTO.java`, `InquiryDTO.java`, `InquiryResponseDTO.java`

## Pages

- `src/main/resources/templates/client/feedback.html`
- `src/main/resources/templates/client/support.html`
- `src/main/resources/templates/admin/support-manager/` (dashboard, feedback, inquiries, inquiry-detail)
- `src/main/resources/static/css/feedback-page.css`, `support-page.css`

## Endpoints

- `GET /client/feedback`, `/client/support`
- `POST /api/client/feedback`, `GET /api/client/feedback`, `/api/client/feedback/reservation/{reservationId}`, `/api/client/feedback/categories`
- `POST /api/client/inquiries`, `GET /api/client/inquiries`, `/api/client/inquiries/{id}`, `/api/client/inquiries/ticket/{ticketNumber}`
- `GET /api/client/inquiries/{id}/pdf`
- `GET /admin/support-manager/dashboard`, `/feedback`, `/inquiries`, `/inquiry/{id}`
- `POST /admin/support-manager/inquiry/{id}/respond`, `/api/inquiry/{id}/status`, `/api/inquiry/{id}/priority`

## How to test

1. Log in as `kasun` / `password123` and open **Support**. Send an inquiry.
2. Log in at `/admin/login` as `supm` / `supm123`. Open the inquiry and reply.
