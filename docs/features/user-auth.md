# Feature: User Authentication

Branch `feature/user-auth`, created from `dev`.

This branch covers the customer account side: register, login, logout and profile.
It starts from `dev`, so the full working application code is present.

## What it does

- Register a customer with username, email, password, full name and phone number.
- Reject a duplicate username, email or phone number.
- Hash passwords with BCrypt.
- Log in and start a customer session (`userId`, `loggedInUser`).
- Log out and clear the session.
- View and update the customer profile.

## Main code files

- `src/main/java/com/SpotOn/controller/AuthController.java`
- `src/main/java/com/SpotOn/controller/UserProfileController.java`
- `src/main/java/com/SpotOn/service/UserService.java`
- `src/main/java/com/SpotOn/model/User.java`
- `src/main/java/com/SpotOn/repository/UserRepository.java`
- `src/main/java/com/SpotOn/config/SecurityConfig.java`
- `src/test/java/com/SpotOn/service/UserServiceTest.java`
- `src/test/java/com/SpotOn/IntegrationFlowTest.java` (register, login and wrong password tests)

## Pages

- `src/main/resources/templates/client/index.html` (landing page and login dialog)
- `src/main/resources/templates/client/profile.html`
- `src/main/resources/static/css/landing-page.css`
- `src/main/resources/static/css/profile-page.css`

## Endpoints

- `GET /` - landing page
- `POST /api/register` - create customer account
- `POST /login` - customer login
- `GET /dashboard` - customer dashboard (login required)
- `GET /client/profile` - profile page
- `GET /logout` - log out

## Screenshots

![Landing page](../screenshots/01-landing-page.png)

![Customer login](../screenshots/02-login.png)

## How to test

1. Open `/` and click **SIGN IN**.
2. Log in with `nimal` / `password123`.
3. Run `mvn test -Dtest=UserServiceTest,IntegrationFlowTest`.
