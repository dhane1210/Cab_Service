#!/usr/bin/env python3
"""Replay a short fictional drive for an accepted demo booking."""

import argparse
from datetime import datetime, timezone
import json
import os
import time
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

POINTS = [(6.9271, 79.8612), (6.9273, 79.8615), (6.9276, 79.8618), (6.9280, 79.8620)]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("booking_id", type=int)
    parser.add_argument("--base-url", default="http://127.0.0.1:8080")
    parser.add_argument("--interval", type=float, default=5)
    args = parser.parse_args()
    if args.booking_id <= 0 or args.interval < 0:
        parser.error("Use a positive booking ID and a nonnegative interval")
    token = os.environ.get("CAB_DRIVER_TOKEN")
    if not token:
        parser.error("Set CAB_DRIVER_TOKEN to the demo driver's login token")
    url = f"{args.base_url.rstrip('/')}/driver/bookings/{args.booking_id}/location"
    for index, (latitude, longitude) in enumerate(POINTS):
        if index:
            time.sleep(args.interval)
        payload = {"latitude": latitude, "longitude": longitude,
                   "recordedAt": datetime.now(timezone.utc).isoformat()}
        request = Request(url, data=json.dumps(payload).encode(), method="PUT",
                          headers={"Authorization": f"Bearer {token}", "Content-Type": "application/json"})
        try:
            with urlopen(request, timeout=10):
                print(f"Sent {payload['recordedAt']} ({latitude}, {longitude})", flush=True)
        except (HTTPError, URLError) as error:
            parser.exit(1, f"Location update failed: {error}\n")


if __name__ == "__main__":
    main()
