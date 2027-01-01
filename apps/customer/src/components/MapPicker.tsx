"use client";

import { useEffect, useRef } from "react";
import * as maplibregl from "maplibre-gl";
// @ts-ignore - Next.js resolves this package asset even if the local TypeScript CSS declarations are missing.
import "maplibre-gl/dist/maplibre-gl.css";

interface Coord {
  lat: number;
  lon: number;
}

export function MapPicker({
  pickup,
  destination,
  selecting,
  onPick,
}: {
  pickup: Coord;
  destination: Coord;
  selecting: "pickup" | "destination";
  onPick: (coord: Coord) => void;
}) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<maplibregl.Map | null>(null);
  const pickupMarkerRef = useRef<maplibregl.Marker | null>(null);
  const destMarkerRef = useRef<maplibregl.Marker | null>(null);
  const onPickRef = useRef(onPick);
  onPickRef.current = onPick;

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return;

     maplibregl.setWorkerUrl("/maplibre-gl-worker.js");

    const map = new maplibregl.Map({
      container: containerRef.current,
      style: {
        version: 8,
        sources: {
          osm: {
            type: "raster",
            tiles: ["https://tile.openstreetmap.org/{z}/{x}/{y}.png"],
            tileSize: 256,
            attribution: "&copy; OpenStreetMap contributors",
          },
        },
        layers: [{ id: "osm", type: "raster", source: "osm" }],
      },
      center: [pickup.lon, pickup.lat],
      zoom: 11.5,
    });

    map.addControl(new maplibregl.NavigationControl({ showCompass: false }), "top-right");

    map.on("click", (e) => {
      onPickRef.current({
        lat: Number(e.lngLat.lat.toFixed(4)),
        lon: Number(e.lngLat.lng.toFixed(4)),
      });
    });

    map.on("load", () => {
      map.addSource("route", {
        type: "geojson",
        data: {
          type: "Feature",
          properties: {},
          geometry: {
            type: "LineString",
            coordinates: [
              [pickup.lon, pickup.lat],
              [destination.lon, destination.lat],
            ],
          },
        },
      });
      map.addLayer({
        id: "route-line",
        type: "line",
        source: "route",
        paint: {
          "line-color": "#10b981",
          "line-width": 4,
          "line-dasharray": [2, 1.5],
        },
      });
    });

    pickupMarkerRef.current = new maplibregl.Marker({ color: "#10b981" })
      .setLngLat([pickup.lon, pickup.lat])
      .addTo(map);

    destMarkerRef.current = new maplibregl.Marker({ color: "#f59e0b" })
      .setLngLat([destination.lon, destination.lat])
      .addTo(map);

    mapRef.current = map;
    return () => {
      map.remove();
      mapRef.current = null;
    };
  }, []);

  // Update markers & snap route to real roads via OSRM (falls back to straight line if offline)
  useEffect(() => {
    const map = mapRef.current;
    if (!map) return;

    pickupMarkerRef.current?.setLngLat([pickup.lon, pickup.lat]);
    destMarkerRef.current?.setLngLat([destination.lon, destination.lat]);

    const controller = new AbortController();

    async function drawRoute() {
      let coords: [number, number][] = [
        [pickup.lon, pickup.lat],
        [destination.lon, destination.lat],
      ];

      try {
        const url =
          `https://router.project-osrm.org/route/v1/driving/` +
          `${pickup.lon},${pickup.lat};${destination.lon},${destination.lat}` +
          `?overview=full&geometries=geojson`;
        const res = await fetch(url, { signal: controller.signal });
        if (res.ok) {
          const data = await res.json();
          const geometry = data?.routes?.[0]?.geometry?.coordinates;
          if (Array.isArray(geometry) && geometry.length > 1) {
            coords = geometry;
          }
        }
      } catch {
        // Fallback silently to straight line if aborted or offline
      }

      const src = map?.getSource("route") as maplibregl.GeoJSONSource | undefined;
      src?.setData({
        type: "Feature",
        properties: {},
        geometry: { type: "LineString", coordinates: coords },
      });
    }

    if (map.isStyleLoaded()) {
      drawRoute();
    } else {
      map.once("load", drawRoute);
    }

    return () => controller.abort();
  }, [pickup, destination]);

  return (
    <div className="relative h-[420px] w-full overflow-hidden rounded-2xl border border-slate-800 shadow-xl">
      <div ref={containerRef} className="h-full w-full" />
      <div className="pointer-events-none absolute left-3 top-3 rounded-lg border border-slate-700/80 bg-slate-950/90 px-3 py-1.5 text-xs font-medium text-slate-200 backdrop-blur">
        Click map to set{" "}
        <span className={selecting === "pickup" ? "text-emerald-400" : "text-amber-400"}>
          {selecting === "pickup" ? "● Pickup" : "● Drop-off"}
        </span>
      </div>
    </div>
  );
}