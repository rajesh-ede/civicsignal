import { useEffect } from "react";
import {
  MapContainer,
  TileLayer,
  Marker,
  Popup,
  useMap,
} from "react-leaflet";
import L from "leaflet";
import { Link } from "react-router-dom";
import { MapPin } from "lucide-react";

const STATUS_CONFIG = {
  RESOLVED: {
    label: "Resolved",
    color: "#16A34A",
  },
  COMPLETED: {
    label: "Completed",
    color: "#16A34A",
  },
  IN_PROGRESS: {
    label: "In Progress",
    color: "#2563EB",
  },
  ASSIGNED: {
    label: "Assigned",
    color: "#2563EB",
  },
  ACCEPTED: {
    label: "Accepted",
    color: "#2563EB",
  },
  SUBMITTED: {
    label: "Submitted",
    color: "#CA8A04",
  },
  UNDER_REVIEW: {
    label: "Under Review",
    color: "#CA8A04",
  },
  REJECTED: {
    label: "Rejected",
    color: "#DC2626",
  },
  CANCELLED: {
    label: "Cancelled",
    color: "#DC2626",
  },
};

function getReportStatus(report) {
  return (
    report.civicIssueStatus ||
    report.status ||
    "SUBMITTED"
  ).toUpperCase();
}

function getStatusConfig(report) {
  const status = getReportStatus(report);

  return (
    STATUS_CONFIG[status] || {
      label: status.replaceAll("_", " "),
      color: "#64748B",
    }
  );
}

function createStatusIcon(color) {
  return L.divIcon({
    className: "civicsignal-map-marker",
    html: `
      <div style="
        width: 30px;
        height: 30px;
        background: ${color};
        border: 3px solid white;
        border-radius: 50% 50% 50% 0;
        transform: rotate(-45deg);
        box-shadow: 0 2px 8px rgba(0,0,0,0.35);
      ">
        <div style="
          width: 8px;
          height: 8px;
          background: white;
          border-radius: 50%;
          margin: 8px auto;
        "></div>
      </div>
    `,
    iconSize: [30, 30],
    iconAnchor: [15, 30],
    popupAnchor: [0, -28],
  });
}

function MapBoundsController({ reports }) {
  const map = useMap();

  useEffect(() => {
    if (reports.length === 0) return;

    if (reports.length === 1) {
      map.setView(
        [
          Number(reports[0].latitude),
          Number(reports[0].longitude),
        ],
        15
      );
      return;
    }

    const bounds = reports.map((report) => [
      Number(report.latitude),
      Number(report.longitude),
    ]);

    map.fitBounds(bounds, {
      padding: [40, 40],
      maxZoom: 15,
    });
  }, [map, reports]);

  return null;
}

function MapLegend() {
  const legendItems = [
    { label: "Resolved", color: "#16A34A" },
    { label: "In Progress", color: "#2563EB" },
    { label: "Submitted / Under Review", color: "#CA8A04" },
    { label: "Rejected / Cancelled", color: "#DC2626" },
  ];

  return (
    <div className="flex flex-wrap gap-x-5 gap-y-3 border-t border-slate-100 bg-white p-4">
      {legendItems.map((item) => (
        <div key={item.label} className="flex items-center gap-2">
          <span
            className="h-3 w-3 rounded-full"
            style={{ backgroundColor: item.color }}
          />
          <span className="text-xs font-medium text-slate-600">
            {item.label}
          </span>
        </div>
      ))}
    </div>
  );
}

function CitizenReportMap({ reports }) {
  const validReports = reports.filter((report) => {
    const lat = Number(report.latitude);
    const lng = Number(report.longitude);

    return (
      report.latitude !== null &&
      report.latitude !== undefined &&
      report.longitude !== null &&
      report.longitude !== undefined &&
      Number.isFinite(lat) &&
      Number.isFinite(lng) &&
      lat >= -90 &&
      lat <= 90 &&
      lng >= -180 &&
      lng <= 180
    );
  });

  const defaultCenter = validReports.length
    ? [
        Number(validReports[0].latitude),
        Number(validReports[0].longitude),
      ]
    : [20.5937, 78.9629];

  return (
    <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
      <div className="flex flex-col gap-2 border-b border-slate-100 p-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
            <MapPin className="text-blue-600" size={20} />
            Your Report Locations
          </h2>

          <p className="mt-1 text-sm text-slate-500">
            Explore your submitted civic reports by location and status.
          </p>
        </div>

        <span className="w-fit rounded-full bg-blue-50 px-3 py-1 text-sm font-semibold text-blue-700">
          {validReports.length} Reports
        </span>
      </div>

      {validReports.length === 0 ? (
        <div className="flex h-80 flex-col items-center justify-center px-5 text-center">
          <MapPin size={40} className="text-slate-300" />

          <h3 className="mt-4 font-semibold text-slate-800">
            No report locations available
          </h3>

          <p className="mt-2 max-w-sm text-sm text-slate-500">
            Submit a civic report with location coordinates to see it on your map.
          </p>

          <Link
            to="/citizen/report-issue"
            className="mt-5 rounded-lg bg-blue-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-blue-700"
          >
            Report an Issue
          </Link>
        </div>
      ) : (
        <>
          <MapContainer
            center={defaultCenter}
            zoom={13}
            scrollWheelZoom={true}
            style={{
              height: "480px",
              width: "100%",
            }}
          >
            <MapBoundsController reports={validReports} />

            <TileLayer
              attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
              url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
            />

            {validReports.map((report) => {
              const status = getStatusConfig(report);

              return (
                <Marker
                  key={report.id}
                  position={[
                    Number(report.latitude),
                    Number(report.longitude),
                  ]}
                  icon={createStatusIcon(status.color)}
                >
                  <Popup>
                    <div className="min-w-48 space-y-2">
                      <p className="font-bold text-slate-900">
                        {report.categoryName ||
                          report.categoryCode ||
                          "Civic Issue"}
                      </p>

                      <p className="text-sm text-slate-600">
                        {report.description}
                      </p>

                      <p className="text-xs font-semibold">
                        Status:{" "}
                        <span style={{ color: status.color }}>
                          {status.label}
                        </span>
                      </p>

                      <Link
                        to={`/citizen/my-reports/${report.id}`}
                        className="inline-block text-sm font-semibold text-blue-600 hover:underline"
                      >
                        View Report Details →
                      </Link>
                    </div>
                  </Popup>
                </Marker>
              );
            })}
          </MapContainer>

          <MapLegend />
        </>
      )}
    </div>
  );
}

export default CitizenReportMap;