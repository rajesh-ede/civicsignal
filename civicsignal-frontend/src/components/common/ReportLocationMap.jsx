import { useEffect } from "react";
import {
  MapContainer,
  TileLayer,
  Marker,
  Popup,
  useMap,
} from "react-leaflet";

function MapController({ position }) {
  const map = useMap();

  useEffect(() => {
    map.setView(position, 16);

    const timer = window.setTimeout(() => {
      map.invalidateSize();
    }, 200);

    return () => window.clearTimeout(timer);
  }, [map, position]);

  return null;
}

function ReportLocationMap({
  latitude,
  longitude,
  locationDescription,
}) {
  const lat = Number(latitude);
  const lng = Number(longitude);

  const isValidLocation =
    latitude !== null &&
    latitude !== undefined &&
    longitude !== null &&
    longitude !== undefined &&
    Number.isFinite(lat) &&
    Number.isFinite(lng) &&
    lat >= -90 &&
    lat <= 90 &&
    lng >= -180 &&
    lng <= 180;

  if (!isValidLocation) {
    return (
      <div className="flex h-80 w-full items-center justify-center rounded-xl border border-slate-200 bg-slate-50 px-4 text-center">
        <p className="text-sm text-slate-500">
          Location coordinates are not available for this report.
        </p>
      </div>
    );
  }

  const position = [lat, lng];

  return (
    <div className="w-full overflow-hidden rounded-xl border border-slate-200">
      <MapContainer
        center={position}
        zoom={16}
        scrollWheelZoom={true}
        style={{
          height: "420px",
          width: "100%",
        }}
      >
        <MapController position={position} />

        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />

        <Marker position={position}>
          <Popup>
            <div className="max-w-48">
              <p className="font-semibold text-slate-900">
                Reported Civic Issue
              </p>

              <p className="mt-1 text-sm text-slate-600">
                {locationDescription || "Reported issue location"}
              </p>

              <p className="mt-2 text-xs text-slate-500">
                {lat.toFixed(6)}, {lng.toFixed(6)}
              </p>
            </div>
          </Popup>
        </Marker>
      </MapContainer>
    </div>
  );
}

export default ReportLocationMap;