
import {
  AlertCircle,
  LoaderCircle,
  RefreshCw,
  MapPin,
  ArrowLeft,
  MapPinned,
  Info,
  Layers3,
} from "lucide-react";

import { Link } from "react-router-dom";

import useCitizenReportMap from "../hooks/useCitizenReportMap";
import CitizenReportMap from "../components/CitizenReportMap";

function CitizenMapPage() {
  const {
    reports,
    isLoading,
    error,
    refreshReports,
  } = useCitizenReportMap();

  return (
    <main className="min-h-screen bg-slate-50 px-4 py-6 sm:px-6 sm:py-8 lg:px-8">
      <div className="mx-auto max-w-7xl">

        {/* Navigation */}
        <Link
          to="/citizen/dashboard"
          className="mb-6 inline-flex items-center gap-2 text-sm font-semibold text-slate-600 transition-colors hover:text-blue-700"
        >
          <ArrowLeft size={17} />
          Back to Dashboard
        </Link>

        {/* Page Header */}
        <section className="mb-8">
          <div className="flex flex-col gap-5 sm:flex-row sm:items-start sm:justify-between">

            <div className="max-w-2xl">
              <div className="mb-3 inline-flex items-center gap-2 rounded-full border border-blue-100 bg-blue-50 px-3 py-1.5 text-xs font-bold uppercase tracking-wide text-blue-700">
                <MapPinned size={15} />
                Location Intelligence
              </div>

              <h1 className="text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
                Civic Issue Map
              </h1>

              <p className="mt-3 text-sm leading-6 text-slate-600 sm:text-base">
                View the geographical locations of your submitted civic
                reports. Select a map marker to explore individual
                report details.
              </p>
            </div>

            <button
              type="button"
              onClick={refreshReports}
              disabled={isLoading}
              className="inline-flex min-h-11 items-center justify-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 shadow-sm transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
            >
              <RefreshCw
                size={16}
                className={isLoading ? "animate-spin" : ""}
              />
              Refresh Map
            </button>

          </div>
        </section>

        {/* Loading State */}
        {isLoading && (
          <section className="flex min-h-[360px] flex-col items-center justify-center rounded-2xl border border-slate-200 bg-white px-5 text-center shadow-sm">
            <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-blue-50">
              <LoaderCircle
                size={28}
                className="animate-spin text-blue-700"
              />
            </div>

            <h2 className="mt-5 font-semibold text-slate-900">
              Loading report locations
            </h2>

            <p className="mt-2 text-sm text-slate-500">
              Fetching your submitted civic reports.
            </p>
          </section>
        )}

        {/* Error State */}
        {!isLoading && error && (
          <section className="rounded-2xl border border-red-200 bg-white p-5 shadow-sm sm:p-7">
            <div className="flex items-start gap-4">
              <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-red-50">
                <AlertCircle size={23} className="text-red-600" />
              </div>

              <div className="min-w-0 flex-1">
                <h2 className="font-bold text-slate-900">
                  Unable to load report locations
                </h2>

                <p className="mt-2 break-words text-sm leading-6 text-slate-600">
                  {error}
                </p>

                <button
                  type="button"
                  onClick={refreshReports}
                  className="mt-5 inline-flex items-center gap-2 rounded-lg bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-blue-800"
                >
                  <RefreshCw size={15} />
                  Try Again
                </button>
              </div>
            </div>
          </section>
        )}

        {/* Map Content */}
        {!isLoading && !error && (
          <div className="space-y-6">

            {/* Statistics */}
            <section className="grid gap-4 sm:grid-cols-2">

              <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-sm font-medium text-slate-500">
                      Reports with Locations
                    </p>

                    <p className="mt-2 text-3xl font-bold tracking-tight text-slate-900">
                      {reports.length}
                    </p>
                  </div>

                  <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-blue-50">
                    <MapPin size={23} className="text-blue-700" />
                  </div>
                </div>

                <p className="mt-3 text-xs text-slate-500">
                  Your reports displayed on the map
                </p>
              </div>

              <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-sm font-medium text-slate-500">
                      Map Overview
                    </p>

                    <p className="mt-2 text-3xl font-bold tracking-tight text-slate-900">
                      <Layers3 size={27} className="text-slate-700" />
                    </p>
                  </div>

                  <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-slate-100">
                    <MapPinned size={23} className="text-slate-700" />
                  </div>
                </div>

                <p className="mt-3 text-xs text-slate-500">
                  Interactive geographical report view
                </p>
              </div>

            </section>

            {/* Map Section */}
            <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">

              <div className="flex flex-col gap-3 border-b border-slate-100 px-4 py-4 sm:flex-row sm:items-center sm:justify-between sm:px-6">
                <div>
                  <h2 className="font-bold text-slate-900">
                    Your Report Locations
                  </h2>

                  <p className="mt-1 text-xs text-slate-500">
                    Explore your submitted reports geographically.
                  </p>
                </div>

                <div className="inline-flex w-fit items-center gap-2 rounded-full bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-700">
                  <span className="h-2 w-2 rounded-full bg-emerald-500" />
                  Interactive Map
                </div>
              </div>

              <div className="p-3 sm:p-5">
                <CitizenReportMap reports={reports} />
              </div>

            </section>

            {/* Information Panel */}
            <section className="flex gap-4 rounded-2xl border border-blue-100 bg-blue-50/70 p-5 sm:p-6">
              <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-white">
                <Info size={21} className="text-blue-700" />
              </div>

              <div>
                <h3 className="font-bold text-slate-900">
                  Understanding your report map
                </h3>

                <p className="mt-2 text-sm leading-6 text-slate-600">
                  Each available marker represents a submitted civic
                  report. Select a marker to view its information and
                  navigate to the corresponding report details.
                </p>
              </div>
            </section>

          </div>
        )}
      </div>
    </main>
  );
}

export default CitizenMapPage;
