# Feature: Vehicle Management

Branch `feature/vehicle-management`, created from `dev`.

This branch covers customer vehicles and the Vehicle Manager view.
It starts from `dev`, so the full working application code is present.

## What it does

- Add a car, bike, van or jeep with license plate, brand, model, colour and year.
- Check license plates for duplicates.
- List a customer's own vehicles.
- Let the Vehicle Manager see all vehicles in the system, type counts and recent vehicles.

## Main code files

- `src/main/java/com/SpotOn/controller/VehicleController.java`
- `src/main/java/com/SpotOn/controller/VehicleManagerController.java`
- `src/main/java/com/SpotOn/model/Vehicle.java`
- `src/main/java/com/SpotOn/model/Car.java`, `Bike.java`, `Van.java`, `Jeep.java`
- `src/main/java/com/SpotOn/repository/VehicleRepository.java`
- `src/main/java/com/SpotOn/service/VehicleService.java`
- `src/main/java/com/SpotOn/dto/VehicleDTO.java`, `CarDTO.java`, `BikeDTO.java`, `VanDTO.java`, `JeepDTO.java`

## Pages

- `src/main/resources/templates/client/vehicles.html`
- `src/main/resources/templates/admin/vehicle-manager/dashboard.html`
- `src/main/resources/templates/admin/vehicle-manager/vehicles.html`
- `src/main/resources/static/css/vehicles-page.css`

## Endpoints

- `GET /client/vehicles/api` - list own vehicles
- `POST /client/vehicles/api/car`, `/bike`, `/jeep`, `/van` - add a vehicle
- `GET /client/vehicles/api/check-license-plate/{licensePlate}`
- `GET /admin/vehicle-manager/vehicles` - manager vehicle list
- `GET /admin/vehicle-manager/dashboard`

## How to test

1. Log in as `kasun` / `password123` and open **Vehicles**. Add a vehicle.
2. Log in at `/admin/login` as `vehm` / `vehm123` and open `/admin/vehicle-manager/vehicles`.
