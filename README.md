# Mega City Cab API

A Spring Boot backend for booking rides, tracking the assigned driver, and issuing a server-calculated fare. This project started as a university cab booking system and was extended into a locally runnable full-stack demo.

[![Backend CI](https://github.com/dhane1210/Cab_Service/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/dhane1210/Cab_Service/actions/workflows/ci-cd.yml)

[React frontend and walkthrough](https://github.com/dhane1210/cab-service) · [Development checklist](TASKS.md)

## What it does

- **Roles and ownership** — Spring Security uses JWTs and BCrypt passwords. Customers can act on their own bookings, drivers can access their assigned trips, and admins manage fleet assignment and pricing.
- **Booking lifecycle** — Requests move from `PENDING` to `ACCEPTED`, `VERIFIED`, and `FINALIZED`. A pending ride can be cancelled. Transactional driver assignment prevents two active trips from reserving the same driver.
- **Routing and fares** — OSRM calculates driving distance and duration from pickup and drop-off coordinates. The API calculates the estimate and final bill with decimal arithmetic using configurable pricing, tax, discount, and waiting charges.
- **Live location** — The assigned driver shares a timestamped location during an active trip. The customer can see the latest point and MySQL calculates straight-line distance to the pickup. Finalization clears the stored location.

## Run locally

Requires Docker with Compose v2. From the backend checkout, copy the example environment file on first setup and start the stack.

```bash
cp .env.example .env
docker compose up --build -d --wait
```

Open [Swagger UI](http://localhost:8080/swagger-ui.html). Flyway applies the schema and seeds pricing on startup. MySQL uses a persistent volume and stays on the Compose network. Use `docker compose down` to stop the stack and keep its data.

For driving routes, prepare the Sri Lanka road data once and enable the maps profile.

```bash
bash scripts/prepare_osrm.sh
docker compose --profile maps up --build -d --wait
```

Set `CAB_PORT` in `.env` if port 8080 is busy. The frontend can point to that port through its `BACKEND_URL` setting. For map data attribution, see [OpenStreetMap](https://www.openstreetmap.org/copyright) and the [Geofabrik Sri Lanka extract](https://download.geofabrik.de/asia/sri-lanka.html).

## Try the API

| Step | Role | Endpoint |
| --- | --- | --- |
| Create a customer account | Public | `POST /user/add-user` |
| Get a session token | Public | `POST /user/login` |
| Find a driver and request a ride | Customer | `GET /customer/available-drivers`, `POST /customer/add-booking` |
| Accept the request | Admin | `PUT /admin/accept-booking/{bookingId}` |
| Verify the trip | Assigned driver | `POST /driver/verify-customer` |
| Finalize and view the bill | Booking owner | `PUT /customer/finalize-booking/{bookingId}`, `GET /customer/view-bill/{bookingId}` |

Demo usernames are `demo-admin` and `demo-driver`. Use the corresponding `DEMO_ADMIN_PASSWORD` or `DEMO_DRIVER_PASSWORD` value from your local `.env`, and paste the returned token into Swagger's **Authorize** dialog. The demo profile creates these accounts on a fresh database. The admin's driver registration screen manages fleet records. Only the seeded demo driver has a linked driver login in the default setup.

For a manual trip, send the driver's ID and a distance in kilometers. At the demo prices, this 10 km trip with five units of waiting time produces a total of Rs. 1,165.00.

```json
{
  "driverId": 1,
  "startLocation": "University",
  "endLocation": "Station",
  "distance": 10,
  "waitingTime": 5
}
```

For location tracking, include pickup coordinates, accept the trip, then send locations with `PUT /driver/bookings/{bookingId}/location`. The owner reads the latest point through `GET /customer/bookings/{bookingId}/location`. The [replay script](scripts/replay_driver_location.py) can send fictional positions using the assigned driver's JWT in `CAB_DRIVER_TOKEN`.

## Architecture and checks

```mermaid
flowchart LR
    Client["React UI or Swagger"] --> API["Spring Boot API"]
    API --> Auth["Spring Security"]
    API --> DB[("MySQL")]
    API --> Routing["OSRM driving routes"]
    Flyway --> DB
```

**Stack:** Java 17, Spring Boot, Spring Security, Spring Data JPA, MySQL, Flyway, OSRM, Docker Compose, and GitHub Actions.

CI runs Maven tests against disposable MySQL and starts the Compose stack to check backend readiness and OpenAPI. The integration suite covers ownership, competing driver reservations, booking transitions, location updates, and billing.

To run the suite on the host, set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` for a dedicated MySQL test database and provide a Base64 `JWT_SECRET` for testing. Then run:

```bash
cd CabService
./mvnw -B verify
```

The bundled settings are for a local demo. Keep your own credentials in the ignored `.env`.
