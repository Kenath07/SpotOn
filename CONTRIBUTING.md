# Contributing to SpotOn

Thanks for your interest in SpotOn. This guide explains the branch model and the checks to run before a pull request.

## Branch model

- `main` - stable code. Only merge tested code here.
- `dev` - integration branch. Feature work merges here first.
- `feature/<name>` - one branch per feature (for example `feature/payment-payhere`).
- `fix/<name>` - one branch per bug fix.

Feature notes for each area are in `docs/features/`.

## Steps for a change

1. Create a branch from `dev`:
   ```bash
   git checkout dev
   git pull
   git checkout -b feature/my-change
   ```
2. Make the change. Keep it small and focused.
3. Run the build and tests:
   ```bash
   export DB_PASSWORD='your-mysql-password'
   mvn test
   ```
   Tests use the MySQL database `spoton_test`.
4. Commit with a clear message and push your branch.
5. Open a pull request to `dev`.

## Rules

- Never commit real secrets, keys, `.env` files or database passwords. Use environment variables and `.env.example` placeholders.
- Keep demo data rules intact (`spoton_db` is not changed by tests).
- Do not change `spring.datasource` defaults to real credentials.
- Test the pages you touched in a browser before you open the pull request.

## Reporting bugs

Open an issue with the steps to reproduce, what you expected and what happened. Do not include passwords or keys in the issue.
