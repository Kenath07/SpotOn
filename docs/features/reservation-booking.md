# Feature: Reservation and Booking

Branch `feature/reservation-booking`, created from `dev`.

This branch covers slot booking for customers and the Reservation Manager tools.
It starts from `dev`, so the full working application code is present.

## What it does

- Show the customer dashboard with free slots, VIP slots and active lots.
- Select a lot, a free slot, a vehicle and a start and end time.
- Hold the slot for the booking and calculate the estimated price from lot pricing.
- List the customer's reservations, filter them and cancel a booking.
- Download a reservation PDF.
- Let the Reservation Manager see all reservations, view users and vehicles, book a slot for a customer, confirm or cancel a booking and clean up expired slot holds.

## Main code files

- `src/main/java/com/SpotOn/controller/ClientReservationController.java`
- `src/main/java/com/SpotOn/controller/ReservationManagerController.java`
- `src/main/java/com/SpotOn/model/Reservation.java`
- `src/main/java/com/SpotOn/repository/ReservationRepository.java`
- `src/main/java/com/SpotOn/service/ReservationService.java`
- `src/main/java/com/SpotOn/service/ReservationPdfService.java`
- `src/main/java/com/SpotOn/dto/CreateReservationDTO.java`, `ReservationDTO.java`, `UpdateReservationDTO.java`

## Pages

- `src/main/resources/templates/client/dashboard.html`
- `src/main/resources/templates/client/new-reservation.html`
- `src/main/resources/templates/client/reservations.html`
- `src/main/resources/templates/admin/reservation-manager/` (dashboard, reservations, manage)
- `src/main/resources/static/css/dashboard-page.css`, `new-reservation.css`, `reservation-page.css`

## Endpoints

- `GET /dashboard`, `/client/new-reservation`, `/client/reservations`
- `GET /api/client/reservations/lots`, `/lots/{lotId}/slots`, `/slots/{slotId}/info`, `/vehicles`, `/active`, `/{reservationId}`
- `POST /api/client/reservations/slots/{slotId}/block`, `/calculate-price`, `/{reservationId}/confirm`, `/{reservationId}/cancel`
- `GET /api/client/reservations/{reservationId}/pdf`, `/pdf/all`
- `GET /api/admin/reservation-manager/dashboard`, `/lots`, `/reservations`, `/users`
- `POST /api/admin/reservation-manager/reservations`, `/{reservationId}/confirm`, `/{reservationId}/cancel`, `/cleanup/expired-blocks`

## Screenshots

![Customer dashboard](../screenshots/03-customer-dashboard.png)

![Reservations and QR ticket](../screenshots/04-reservations.png)

## How to test

1. Log in as `nimal` / `password123` and open **Reservations**.
2. Log in at `/admin/login` as `resm` / `resm123` and open the reservation manager pages.
3. Run `mvn test -Dtest=IntegrationFlowTest`.
