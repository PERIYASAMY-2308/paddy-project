# Paddy Procurement – Farmer Registration & Slot Booking

Farmer-facing panel: mobile OTP → registration → center → date/slot → capacity check (alternatives if full) → confirmed token with QR.

```
paddy-booking/
  database/   schema.sql, seed.sql        (MySQL 8)
  backend/    Spring Boot 3 REST API      (Java 17, Maven)
  frontend/   index.html, styles.css, app.js (vanilla JS)
```

## Run locally

1. **Database**
   ```
   mysql -u root -p < database/schema.sql
   mysql -u root -p < database/seed.sql
   ```
2. **Backend** (port 8080)
   ```
   cd backend
   DB_USER=root DB_PASS=yourpass mvn spring-boot:run
   ```
3. **Frontend** – serve the folder statically, e.g.
   ```
   cd frontend && python3 -m http.server 5500
   ```
   Open http://localhost:5500. If the API isn't on localhost:8080, edit `API` at the top of `app.js`.

## Mock OTP (development only)

`app.mock-otp=true` in `application.properties` makes the API return the OTP as `devOtp`, and the UI shows it in a
yellow "DEVELOPMENT MODE" box. **This is not real security.** For production set `app.mock-otp=false` and implement
`SmsService.send()` with your SMS gateway. OTPs are stored only as SHA-256 hashes, expire in 5 min, allow 5 attempts,
and are rate-limited to 5 requests / 10 min per number. They are never logged.

## REST API

| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | /api/auth/request-otp `{mobile}` | – | Send OTP |
| POST | /api/auth/verify-otp `{mobile, otp}` | – | Returns session token + profile |
| GET | /api/farmer/me | Bearer | Profile (bank account masked) |
| POST | /api/farmer/me (multipart) | Bearer | Create/update profile + optional document |
| GET | /api/centers | – | Active centers |
| GET | /api/centers/{id}/slots | – | Upcoming slots with remaining capacity |
| POST | /api/bookings `{slotId}` | Bearer | Book; `409 SLOT_FULL` returns `alternatives` |

## Notes
- Capacity check and booking happen in one transaction with a row lock – no overbooking.
- One upcoming confirmed booking per farmer.
- Token format `PDY-XXXXXXXX`; QR encodes `PADDY|token|centerId|date|time` (rendered client-side with qrcodejs).
- Sensitive data: account number is returned only masked; errors never echo input values.
- Seed data marks the 08:00 slot tomorrow at Thanjavur DPC as full, to demo alternatives.
- Sessions are in-memory; use JWT/Redis if running multiple backend instances.
- Out of scope: officer login, queue management, inspection, procurement, payment.
