# Cab Service

A Spring Boot backend for cab bookings. Customers request a driver, admins accept bookings, drivers verify their assigned trips, and customers finalize trips and view their bills.

[![Backend CI](https://github.com/dhane1210/Cab_Service/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/dhane1210/Cab_Service/actions/workflows/ci-cd.yml)

## Run the demo

Install Java 17, Docker Compose, and OpenSSL. From the repository root, run the following in one shell. Keep the same MySQL passwords when restarting with an existing Compose volume.

```bash
export DB_URL='jdbc:mysql://127.0.0.1:3306/cab_demo'
export DB_USERNAME=cab
export DB_PASSWORD="$(openssl rand -hex 16)"
export DEMO_MYSQL_ROOT_PASSWORD="$(openssl rand -hex 16)"
export JWT_SECRET="$(openssl rand -base64 32)"
export DEMO_ADMIN_PASSWORD="$(openssl rand -hex 16)"
export DEMO_DRIVER_PASSWORD="$(openssl rand -hex 16)"

docker compose up -d --wait
(cd CabService && SPRING_PROFILES_ACTIVE=demo ./mvnw spring-boot:run)
```

Open [Swagger UI](http://localhost:8080/swagger-ui.html). Flyway creates the schema and initial pricing in a fresh database. The demo profile binds the app to localhost and creates the fictional accounts `demo-admin` and `demo-driver` using the passwords from the environment. The default profile expects an external database and signing key.

## Try a booking

1. Call `POST /user/add-user` with a new username and password. Save the returned customer ID and token.
2. Log in as `demo-admin` using `POST /user/login`. Use the admin token in Swagger's **Authorize** dialog and call `GET /admin/drivers-with-cars` to find the demo driver's ID.
3. Replace the token with the customer's token. Call `POST /customer/add-booking` with the demo driver's ID substituted for `1` in the example below. Use `GET /customer/view-bookings/{customerId}` to find the booking ID.

   ```json
   {"startLocation":"University","endLocation":"Station","driverId":1,"distance":10,"waitingTime":5}
   ```

4. Use the admin token to call `PUT /admin/accept-booking/{bookingId}`.
5. Log in as `demo-driver`. Use the driver's token to call `POST /driver/verify-customer` with the driver ID and customer ID as query parameters.
6. Use the customer token to call `PUT /customer/finalize-booking/{bookingId}`, then `GET /customer/view-bill/{bookingId}`. Initial pricing gives a total of 115.00 for five units of waiting time.

## Demo live driver tracking

Create a booking as above with these extra fields to enable pickup distance.

```json
{"pickupLatitude":6.9280,"pickupLongitude":79.8620}
```

After the admin accepts the booking, log in as `demo-driver` and run the replay with its JWT and the booking ID. The script uses Python 3 and sends a fictional coordinate every five seconds.

```bash
read -rs CAB_DRIVER_TOKEN
export CAB_DRIVER_TOKEN
python3 scripts/replay_driver_location.py 123
unset CAB_DRIVER_TOKEN
```

In Swagger UI, use the **customer's** token to poll `GET /customer/bookings/{bookingId}/location`. The response contains `latitude`, `longitude`, `recordedAt` (UTC), and `straightLineDistanceToPickupMeters`. Distance is null when no pickup coordinates were provided. Use the timestamp to mark a stopped feed as stale. The response is `404` until the driver sends the first point.

A driver client uses `PUT /driver/bookings/{bookingId}/location` with coordinates and an ISO-8601 timestamp. The API rejects out-of-order locations and timestamps received more than 60 seconds after capture. Only the assigned driver can write and only the booking owner can read while the booking is accepted or verified. Finalization deletes the latest point. The app stores one point per booking.

## Project structure

```mermaid
flowchart LR
    Client[Swagger UI or API client] --> Security[Spring Security and JWT]
    Security --> Controllers
    Controllers --> Services
    Services --> Repositories[Spring Data JPA]
    Repositories --> MySQL
    Flyway --> MySQL
```

Bookings progress through `PENDING → ACCEPTED → VERIFIED → FINALIZED`. Customer cancellation changes a pending booking to `CANCELLED`. The backend owns booking and bill totals. API consumers should take the customer identity from login, use uppercase statuses, and fetch bills after finalization. The former PDF and manual bill-update routes have been removed.

## Development workflow

Create a short-lived branch from `master`, open a pull request, and squash-merge once **Build and test** passes. GitHub Actions runs the Maven suite with disposable MySQL. To run the suite locally, point the three `DB_*` variables at a dedicated MySQL test database, supply `JWT_SECRET`, and run `cd CabService && ./mvnw -B verify`.

This release targets a fresh schema. Use a separate database for old installations. Before making the repository public, rotate any real historical credentials and audit all reachable Git refs for sensitive data.
