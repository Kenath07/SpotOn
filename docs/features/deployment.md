# Feature: Deployment Configuration

Branch `feature/deployment`, created from `dev`.

This branch covers configuration and files needed to run the app on a server or with Docker.
It starts from `dev`, so the full working application code is present.

## What it does

- Run the app as a single jar with `java -jar` on a port from the environment.
- Read secrets from environment variables only (`DB_PASSWORD`, PayHere keys, Gmail password).
- Use default database name `spoton_db`.
- Create tables with Hibernate `ddl-auto=update` and seed demo data on a fresh database.
- Health check at `/actuator/health` that does not fail when Gmail is down.
- Provide `Dockerfile`, `Procfile`, `.env.example`, `DEPLOY.md`, README and screenshots.
- Keep build output, IDE files and real secrets out of Git.

## Main files

- `pom.xml`
- `src/main/resources/application.properties`
- `src/test/resources/application-test.properties`
- `Dockerfile`, `.dockerignore`
- `Procfile`
- `.env.example`
- `DEPLOY.md`
- `README.md`
- `docs/screenshots/`
- `.gitignore`
- `.github/workflows/ci.yml` (CI build and tests)
- `LICENSE`, `CONTRIBUTING.md`

## How to test

1. Build: `mvn clean package -DskipTests`.
2. Set `DB_PASSWORD` and run: `java -jar target/spoton.jar`.
3. Open `/actuator/health` and check for `{"status":"UP"}`.
4. Run tests with `mvn test` (needs a MySQL database `spoton_test`).
