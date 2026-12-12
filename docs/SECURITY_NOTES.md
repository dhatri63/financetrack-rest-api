# Security and Submission Notes

## Verified behavior (during local development)

- ADMIN login returns a signed JWT and can read protected finance APIs.
- Finance endpoints without an access token return `401`.
- Authenticated USER attempts to list customer records return `403`.
- BCrypt protects password hashes; JWTs expire after one hour and use a Base64-encoded secret containing at least 32 random bytes.
- Docker Compose binds HTTP 8080 and PostgreSQL 5432 to `127.0.0.1`.
- Validation rejected a negative expense amount with HTTP 400.
- Docker `GET /api/v1/health` and `GET /v3/api-docs` both returned HTTP 200 in local smoke tests.

## Authorization policy

- Public: health, register, login, Swagger/OpenAPI schema.
- ADMIN: all finance operations, DELETE, and STAFF account creation.
- STAFF: finance operations except DELETE; no admin routes.
- USER: own `/auth/me` account details; **finance resources are intentionally unavailable** because owner-scoped authorization has not been implemented.

## Not implemented / known hardening gaps

- No server-side request rate limiter; login attempts should be limited before deployment.
- No per-customer user finance endpoints/record ownership checks.
- No complete audit log, SIEM, or production observability setup.
- Database schema is managed with Hibernate `ddl-auto=update` rather than reviewed versioned migrations.
- No complete security integration or production penetration tests.
- No TLS termination, cloud secret manager or key rotation procedure.
- Loan updates/deletions do not fully enforce a repayment-aware business policy.
- API test suite contains mocked unit tests; live DB/API smoke checks supplement but do not replace integrated tests.
- No server-side verification of live stock market prices, and no official banking holiday feed.

## GitHub safety checklist

1. Confirm `.env`, `.env.*` (except `.env.example`), private keys, tokens and credentials are not tracked.
2. Confirm `target/`, local logs and exported project ZIP files are not tracked.
3. `git status --short` before each commit; inspect staged files with `git diff --cached --name-only`.
4. Never upload the previously shared **full project ZIP**: it contains a real `.env` file.
5. Publish only safe code/docs/example credentials, never screenshots showing active access tokens.
6. State the limitations above accurately in the README; this is a local/demo project, not a production financial platform.

## For production development

Implement per-customer authorization and authorization tests, request rate limiting (especially public login/register endpoints), secret management, migrations, HTTPS, dependency scanning and CI, integration tests against a disposable database, and more robust business validation and audit trails before any public launch.
