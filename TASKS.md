# Backend tasks

- [x] Provide a customer-only available-driver endpoint with a limited response.
- [x] Keep booking ownership, billing, driver tracking, and admin authorization in the backend.
- [x] Verify the endpoint and existing Maven tests against MySQL.
- [ ] Confirm the Compose check on the integration PR.
- [ ] Merge Docker packaging before this backend integration change. Merge the frontend integration after the endpoint is available.

Frontend integration lives in the [frontend repository](https://github.com/dhane1210/cab-service).

- [x] Add OSRM Compose profile, route quote API, and configurable distance pricing.
- [x] Verify the Sri Lanka routing data and map booking flow.

- [x] Validate account and booking inputs and handle invalid sessions and incomplete coordinates with client error responses.
