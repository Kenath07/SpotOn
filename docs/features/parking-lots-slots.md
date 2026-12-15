# Feature: Parking Lots and Slots

Branch `feature/parking-lots-slots`, created from `dev`.

This branch covers the Lot Manager and Slot Manager parts of the admin area.
It starts from `dev`, so the full working application code is present.

## What it does

- Create, edit, view and delete parking lots.
- View lots and their slots.
- Generate slots for a lot by row, column and section (Block A, Block B, VIP).
- Delete a slot or a whole section for a lot.
- Show slot status (available, reserved, occupied, blocked) and slot layout.
- Download lot and slot PDF reports.

## Main code files

- `src/main/java/com/SpotOn/controller/LotManagerController.java`
- `src/main/java/com/SpotOn/controller/SlotManagerController.java`
- `src/main/java/com/SpotOn/model/ParkingLot.java`
- `src/main/java/com/SpotOn/model/ParkingSlot.java`
- `src/main/java/com/SpotOn/repository/ParkingLotRepository.java`
- `src/main/java/com/SpotOn/repository/ParkingSlotRepository.java`
- `src/main/java/com/SpotOn/service/ParkingLotService.java`
- `src/main/java/com/SpotOn/service/ParkingSlotService.java`
- `src/main/java/com/SpotOn/service/ParkingLotPdfService.java`
- `src/main/java/com/SpotOn/dto/ParkingLotDTO.java`, `ParkingSlotDTO.java`

## Pages

- `src/main/resources/templates/admin/lot-manager/` (dashboard, lots, create-lot, edit-lot, slots-lots, slots, view-lot-slots, generate-slots)
- `src/main/resources/templates/admin/slot-manager/` (dashboard, slots-lots, slots, view-lot-slots, generate-slots)

## Endpoints

- `GET /admin/lot-manager/lots`, `/create`, `/edit/{id}`, `/view/{id}`
- `POST /admin/lot-manager/create`, `/update/{id}`, `/delete/{id}`
- `GET /admin/lot-manager/lots/pdf`, `/lot/{id}/pdf`, `/slots/pdf`, `/lot/{lotId}/slots/pdf`
- `GET /admin/slot-manager/dashboard`, `/slots`, `/slots-lots`, `/lot/{lotId}/slots`
- `POST /admin/slot-manager/lot/{lotId}/generate`, `/slot/{slotId}/delete`, `/lot/{lotId}/section/{section}/delete`

## Screenshots

![Lot Manager dashboard](../screenshots/08-manager-dashboard.png)

## How to test

1. Log in at `/admin/login` as `lotm` / `lotm123`. Open **All Lots**, create a lot and view its slots.
2. Log in as `slotm` / `slotm123`. Open **Manage Slots** and generate slots for a lot.
