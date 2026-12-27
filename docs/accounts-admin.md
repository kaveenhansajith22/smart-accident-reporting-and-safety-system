# Accounts and admin (Teshan)

## What this part does
Registration, login with a signed token (JWT), role rules for the whole API, admin functions
(service accounts, volunteer approval), and the shared frontend files and pages for login and admin.

## How login works
1. `POST /api/auth/login` checks the email and the BCrypt hash of the password.
2. The server returns a JWT: three Base64 parts (header.payload.signature). The payload holds
   the user id, role, optional service id and an expiry time (120 minutes by default).
3. The browser keeps the token in `localStorage` and sends `Authorization: Bearer <token>` on every call.
4. A filter checks the signature and expiry on every request. If it is valid, Spring Security knows the user and role.
5. URL rules in `SecurityConfig` decide who may call what. No token gives 401. Wrong role gives 403.

## Endpoints

| Method | URL | Who | Body | Result |
|---|---|---|---|---|
| POST | /api/auth/register | public | name, email, phone, password | 201 `{id}`. Always creates a CITIZEN |
| POST | /api/auth/login | public | email, password | 200 `{token, role, name, userId, serviceId}` |
| GET | /api/auth/me | any logged-in user | - | `{userId, role, serviceId}` |
| POST | /api/admin/services | ADMIN | name, email, phone, password, type, latitude, longitude | 201 `{serviceId, userId, name, type}` |
| GET | /api/admin/volunteers/pending | ADMIN | - | list of `{id, userId, name, email, phone, qualification, certificateNo}` |
| PATCH | /api/admin/volunteers/{id}/review?approve=true | ADMIN | - | `{id, status}` |

Errors always use `{ "message": "..." }`: 400 bad input (for example "Email is not valid"), 401 "Please log in",
403 "You are not allowed to do this", 404 not found, 409 conflict (email already registered, application already reviewed).

## Role rules
| Role | May use |
|---|---|
| Public | register, login, GET /api/accidents/active, GET /api/firstaid, /ws/**, the static pages |
| CITIZEN | report, my reports, confirm, photo, volunteer endpoints |
| SERVICE | /api/services/**, accept and status updates |
| ADMIN | /api/admin/** |
Everything else under /api needs a valid login. A volunteer is a CITIZEN with an approved profile.

## Security decisions
- Passwords are stored only as BCrypt hashes (salted, deliberately slow).
- The role of a new account is set on the server, never taken from the request.
- Login gives the same message for a wrong email and a wrong password, so emails cannot be discovered.
- The token signature is checked with a constant-time comparison; a changed payload is rejected.
- The signing secret comes from `app.jwt.secret` in `application-local.properties` (never committed).
  Without it, a random secret is made at each start.
- Sessions are stateless: the token is the login.
- Server text is shown in pages with `textContent`, never `innerHTML`.
- Role checks in the JavaScript only improve the experience. The server enforces the rules.

## Tests (./mvnw clean test, 18 tests, 0 failures)
| Test | What it proves |
|---|---|
| JwtServiceTest (5) | a valid token is read back; a changed payload, another secret, an expired token and garbage are rejected |
| SecurityFlowTest: register and login | a new account is a CITIZEN and gets a token |
| duplicate email | 409 with a message |
| bad registration data | 400 "Email is not valid" |
| wrong password | 401 |
| /me without and with a token | 401, then the role is shown |
| forged token | 401 |
| citizen on an admin URL | 403 |
| admin on an admin URL | 200 |
| service user | has a serviceId, 403 on citizen-only and admin URLs |
| citizen on a service URL | 403 |
| public URL | not blocked |
| admin creates a service | the new account logs in as SERVICE |

## Limitations (stated honestly)
- The JWT code is written by hand with the Java standard library. A real product should use a well-tested JWT library.
- The token is in `localStorage`; a cross-site-scripting bug could steal it. Secure cookies would be safer.
- No rate limiting on login yet, so password guessing is not slowed down.
- The false-alarm button, the accident list, statistics and the escalation timer are future work until the accident
  and dispatch code is available.