# Claims API

A REST API for insurance claims and reimbursement, built with Spring Boot 3 and Java 21. Members submit claims, adjusters review them, and the API computes the reimbursement from coverage rules and the member's annual allowance. The domain is generic and contains no code from any employer.

## Features

- **JWT authentication** with three roles: `MEMBER`, `ADJUSTER`, `ADMIN` (Spring Security, stateless, method-level `@PreAuthorize`)
- **Claim workflow** with enforced transitions and an audit trail of every status change

  `SUBMITTED` -> `UNDER_REVIEW` -> `APPROVED` or `REJECTED`, then `APPROVED` -> `PAID`. A member can cancel while `SUBMITTED`.
- **Reimbursement rules**: per claim type, a coverage rate and an optional per-claim cap, plus an annual limit per member
- **Access control**: members see only their own claims, adjusters review, only admins mark claims paid or change coverage rules
- **Validation and errors**: Bean Validation, RFC 9457 problem responses
- **Database migrations** with Flyway; H2 by default, PostgreSQL with the `postgres` profile
- **OpenAPI/Swagger UI** at `/swagger-ui.html`
- **Tests**: unit tests for the calculator and the workflow, and MockMvc integration tests for the full API flow

## Reimbursement rule

```
eligible      = min(claimed amount, per-claim cap)       (no cap = claimed amount)
reimbursement = eligible x coverage rate, rounded to cents
reimbursement = min(reimbursement, annual limit - already approved this year)
```

Example: a consultation of 200.00 with a cap of 100.00 and a rate of 70% is reimbursed 70.00.

## Run it

Requires Java 21 and Maven.

```bash
mvn spring-boot:run
```

The API starts on http://localhost:8080 with an in-memory database and these demo accounts (local development only; change the password with `DEMO_PASSWORD`, or turn them off with `DEMO_DATA=false`):

| Email | Role |
|---|---|
| member@example.com | MEMBER |
| adjuster@example.com | ADJUSTER |
| admin@example.com | ADMIN |

The demo password is `ChangeMe123!`.

### With PostgreSQL (Docker)

```bash
cp .env.example .env     # set DB_PASSWORD and JWT_SECRET
docker compose up --build
```

In any real deployment set `JWT_SECRET` to a random string of at least 32 characters. The built-in default exists only so the project runs locally.

## Try it

```bash
# log in as the demo member
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"member@example.com","password":"ChangeMe123!"}' | python3 -c 'import sys,json;print(json.load(sys.stdin)["token"])')

# submit a claim
curl -s -X POST localhost:8080/api/claims -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"type":"CONSULTATION","serviceDate":"2026-03-10","amount":200.00,"description":"GP visit"}'
```

## Endpoints

| Method and path | Who |
|---|---|
| `POST /api/auth/register`, `POST /api/auth/login` | public |
| `POST /api/claims` | member |
| `GET /api/claims?status=`, `GET /api/claims/{id}`, `GET /api/claims/{id}/history` | member (own claims), adjuster, admin |
| `POST /api/claims/{id}/cancel` | member (own claim) |
| `POST /api/claims/{id}/review`, `/approve`, `/reject` | adjuster, admin |
| `POST /api/claims/{id}/pay` | admin |
| `GET /api/coverage-rules`, `PUT /api/coverage-rules/{type}` | any user to read, admin to change |

## Tests

```bash
mvn verify
```

## Project layout

```
src/main/java/com/dhafer/claims
  claim/      entities, workflow, reimbursement calculator, service, controller
  coverage/   coverage rules and their admin endpoint
  user/       users, roles, registration and login
  security/   JWT service and request filter
  config/     security, OpenAPI, demo data
  web/        exceptions and the error handler
src/main/resources/db/migration   Flyway SQL
```
