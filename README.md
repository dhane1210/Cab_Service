# Cab Service

A Spring Boot backend for cab bookings. Customers request a driver, admins accept bookings, drivers verify their assigned trips, and customers finalize trips and view their bills.

[![Backend CI](https://github.com/dhane1210/Cab_Service/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/dhane1210/Cab_Service/actions/workflows/ci-cd.yml)

## Run the demo

Install Docker with Compose v2. From the repository root, run the following.

```bash
cp .env.example .env
docker compose up --build -d --wait
```

Open [Swagger UI](http://localhost:8080/swagger-ui.html). Compose builds the backend with Java 17, waits for MySQL, and runs the backend as a non-root user. Flyway applies the schema and initial pricing. The demo logins are `demo-admin` and `demo-driver`, with their local passwords in `.env`.

The backend is published only on localhost. MySQL is reachable through the Compose network. Set `CAB_PORT` in `.env` if port 8080 is occupied. Keep the same MySQL credentials when restarting with an existing volume. Change the example credentials for any shared deployment.

```bash
docker compose ps
docker compose logs -f backend
docker compose down
```

Stopping the stack preserves data in its named volume. For a disposable demo reset, `docker compose down -v` deletes that volume and all demo bookings.

## Try a booking

1. Call `POST /user/add-user` with a new username and password. Save the returned customer ID and token.
2. Log in as `demo-admin` using `POST /user/login`. Use the admin token in Swagger's **Authorize** dialog and call `GET /admin/drivers-with-cars` to find the demo driver's ID.
3. Replace the token with the customer's token. Call `POST /customer/add-booking` with the demo driver's ID substituted for `1` in the example below. Use `GET /customer/view-bookings/{customerId}` to find the booking ID.

   ```json
   {"startLocation":"University","endLocation":"Station","driverId":1,"distance":10,"waitingTime":5}
   ```

4. Use the admin token to call `PUT /admin/accept-booking/{bookingId}`.
5. Log in as `demo-driver`. Use the driver's token to call `POST /driver/verify-customer` with the driver ID and customer ID as query parameters.
6. Use the customer token to call `PUT /customer/finalize-booking/{bookingId}`, then `GET /customer/view-bill/{bookingId}`. Initial pricing gives a total of 1165.00 for 10 km and five units of waiting time.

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

Create a short-lived branch from `master`, open a pull request, and squash-merge once **Build and test** passes. GitHub Actions runs the Maven suite with disposable MySQL and smoke-tests the Docker Compose stack. To run the Maven suite on the host, start a dedicated MySQL test instance reachable from the host, point the three `DB_*` variables at a dedicated MySQL test database, supply `JWT_SECRET`, and run `cd CabService && ./mvnw -B verify`.

This release targets a fresh schema. Use a separate database for old installations. Before making the repository public, rotate any real historical credentials and audit all reachable Git refs for sensitive data.

## Local driving routes

Run `bash scripts/prepare_osrm.sh` once to download and prepare the Sri Lanka road extract. Then start the maps profile:

```sh
docker compose --profile maps up --build -d --wait
```

The frontend displays OpenStreetMap tiles over the internet and calls the backend for route distance, duration, and a fare estimate. OSRM runs inside Compose. The estimate uses the base fare, price per kilometer, tax, and discount. The final invoice also incorporates waiting charges. Admins can change the kilometer rate in Price Configuration. Manual entry works with the default Compose profile.

Road extract supplied by [Geofabrik](https://download.geofabrik.de/asia/sri-lanka.html), using [OpenStreetMap data](https://www.openstreetmap.org/copyright).
