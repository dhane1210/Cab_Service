#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
osrm_image=ghcr.io/project-osrm/osrm-backend@sha256:e1929ae2818226284d7ef007329098a30851c11528ab3712bc9c8d68da78278b
mkdir -p .osrm
if [[ ! -s .osrm/sri-lanka.osm.pbf ]]; then
    curl --fail --location --retry 2 https://download.geofabrik.de/asia/sri-lanka-latest.osm.pbf \
        -o .osrm/sri-lanka.osm.pbf.part
    mv .osrm/sri-lanka.osm.pbf.part .osrm/sri-lanka.osm.pbf
fi
run() { docker run --rm -v "$PWD/.osrm:/data" "$osrm_image" "$@"; }
run osrm-extract -p /opt/car.lua /data/sri-lanka.osm.pbf
run osrm-partition /data/sri-lanka.osrm
run osrm-customize /data/sri-lanka.osrm
