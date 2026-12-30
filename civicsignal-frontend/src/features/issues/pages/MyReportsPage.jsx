
import {
  FileText,
  MapPin,
  CalendarDays,
  RefreshCw,
  AlertCircle,
  ChevronLeft,
  ChevronRight,
  ClipboardList,
  ArrowRight,
  Building2,
  CheckCircle2,
} from "lucide-react";

import { Link } from "react-router-dom";
import useMyReports from "../hooks/useMyReports";

function formatDate(date) {
  return new Date(date).toLocaleString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function getStatusStyle(status) {
  const styles = {
    SUBMITTED: "bg-blue-50 text-blue-700 border-blue-200",
    UNDER_REVIEW: "bg-amber-50 text-amber-700 border-amber-200",
    LINKED: "bg-indigo-50 text-indigo-700 border-indigo-200",
    OPEN: "bg-blue-50 text-blue-700 border-blue-200",
    ASSIGNED: "bg-purple-50 text-purple-700 border-purple-200",
    IN_PROGRESS: "bg-amber-50 text-amber-700 border-amber-200",
    RESOLVED: "bg-green-50 text-green-700 border-green-200",
    CLOSED: "bg-slate-100 text-slate-700 border-slate-200",
    REJECTED: "bg-red-50 text-red-700 border-red-200",
  };

  return styles[status] || "bg-slate-50 text-slate-700 border-slate-200";
}

function formatStatus(status) {
  if (!status) return "Awaiting issue linkage";

  return status
    .replaceAll("_", " ")
    .toLowerCase()
    .replace(/\b\w/g, (char) => char.toUpperCase());
}

function MyReportsPage() {
  const {
    reports,
    isLoading,
    error,
    currentPage,
    totalPages,
    totalElements,
    goToPage,
    refreshReports,
  } = useMyReports();

  return (
    <section className="min-h-screen bg-[#f7f8fa] px-4 py-8 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-6xl">

        {/* Page Header */}
        <div className="mb-8 flex flex-col gap-5 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <div className="mb-3 inline-flex items-center gap-2 rounded-full border border-blue-100 bg-blue-50 px-3 py-1.5 text-xs font-bold tracking-wide text-blue-700">
              <Building2 size={14} />
              CITIZEN PORTAL
            </div>

            <h1 className="text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl">
              My Reports
            </h1>

            <p className="mt-3 max-w-xl text-sm leading-7 text-slate-600 sm:text-base">
              Keep track of the civic issues you've reported and follow
              their progress towards resolution.
            </p>
          </div>

          <Link
            to="/citizen/report-issue"
            className="inline-flex shrink-0 items-center justify-center gap-2 rounded-lg bg-blue-700 px-5 py-3 text-sm font-bold text-white shadow-sm transition hover:bg-blue-800"
          >
            <MapPin size={18} />
            Report New Issue
          </Link>
        </div>

        {/* Report Summary */}
        <div className="mb-7 grid gap-4 sm:grid-cols-2">
          <div className="flex items-center gap-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-blue-50 text-blue-700">
              <ClipboardList size={24} />
            </div>

            <div>
              <p className="text-sm font-medium text-slate-500">
                Total Reports Submitted
              </p>
              <p className="mt-1 text-3xl font-extrabold tabular-nums text-slate-900">
                {totalElements}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-green-50 text-green-700">
              <CheckCircle2 size={24} />
            </div>

            <div>
              <p className="text-sm font-medium text-slate-500">
                Report Management
              </p>
              <p className="mt-1 text-sm font-semibold text-slate-800">
                Follow every report's progress
              </p>
            </div>
          </div>
        </div>

        {/* Error State */}
        {error && (
          <div className="mb-6 flex flex-wrap items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-red-700">
            <AlertCircle size={20} className="mt-0.5 shrink-0" />

            <div className="min-w-0 flex-1 text-sm">
              {error}
            </div>

            <button
              type="button"
              onClick={refreshReports}
              className="text-sm font-bold underline"
            >
              Retry
            </button>
          </div>
        )}

        {/* Loading State */}
        {isLoading && (
          <div className="rounded-xl border border-slate-200 bg-white py-16 text-center">
            <RefreshCw
              size={30}
              className="mx-auto animate-spin text-blue-700"
            />

            <p className="mt-4 text-sm font-medium text-slate-600">
              Loading your reports...
            </p>

            <p className="mt-1 text-xs text-slate-400">
              Please wait while we retrieve your report history.
            </p>
          </div>
        )}

        {/* Empty State */}
        {!isLoading && !error && reports.length === 0 && (
          <div className="rounded-xl border border-slate-200 bg-white px-6 py-16 text-center shadow-sm">
            <div className="mx-auto flex h-16 w-16 items-center justify-center rounded-2xl bg-blue-50 text-blue-700">
              <ClipboardList size={32} />
            </div>

            <h2 className="mt-6 text-xl font-bold text-slate-900">
              No Reports Yet
            </h2>

            <p className="mx-auto mt-3 max-w-md text-sm leading-7 text-slate-500">
              You haven't submitted any civic issues yet. Start by
              reporting a problem in your neighbourhood.
            </p>

            <Link
              to="/citizen/report-issue"
              className="mt-7 inline-flex items-center gap-2 rounded-lg bg-blue-700 px-5 py-3 text-sm font-bold text-white transition hover:bg-blue-800"
            >
              <MapPin size={17} />
              Submit Your First Report
              <ArrowRight size={17} />
            </Link>
          </div>
        )}

        {/* Reports List */}
        {!isLoading && !error && reports.length > 0 && (
          <section>
            <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-xl font-bold text-slate-900">
                  Submitted Reports
                </h2>

                <p className="mt-1 text-sm text-slate-500">
                  Select a report to view its complete details.
                </p>
              </div>

              <button
                type="button"
                onClick={refreshReports}
                className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm font-semibold text-slate-600 transition hover:bg-slate-50"
              >
                <RefreshCw size={15} />
                Refresh
              </button>
            </div>

            <div className="space-y-4">
              {reports.map((report) => {
                const status = report.civicIssueStatus || report.status;

                return (
                  <Link
                    key={report.id}
                    to={`/citizen/my-reports/${report.id}`}
                    className="group block rounded-xl border border-slate-200 bg-white p-5 shadow-sm transition hover:border-blue-300 hover:shadow-md focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-600 sm:p-6"
                  >
                    <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">

                      <div className="flex min-w-0 items-start gap-4">
                        <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-blue-50 text-blue-700">
                          <FileText size={21} />
                        </div>

                        <div className="min-w-0">
                          <h3 className="text-base font-bold text-slate-900 transition group-hover:text-blue-700">
                            {report.categoryName}
                          </h3>

                          <p className="mt-1 break-all text-xs text-slate-500">
                            Report ID: {report.id}
                          </p>

                          {report.civicIssueCode && (
                            <p className="mt-2 inline-flex items-center gap-1.5 text-sm font-semibold text-blue-700">
                              <Building2 size={15} />
                              Issue: {report.civicIssueCode}
                            </p>
                          )}
                        </div>
                      </div>

                      <span
                        className={`w-fit shrink-0 rounded-full border px-3 py-1.5 text-xs font-bold ${getStatusStyle(status)}`}
                      >
                        {formatStatus(status)}
                      </span>
                    </div>

                    <div className="mt-5 flex flex-col gap-3 border-t border-slate-100 pt-4 sm:flex-row sm:items-center sm:justify-between">
                      <div className="flex items-center gap-2 text-xs text-slate-500 sm:text-sm">
                        <CalendarDays size={16} className="shrink-0" />
                        Submitted: {formatDate(report.createdAt)}
                      </div>

                      <span className="inline-flex items-center gap-2 text-sm font-bold text-blue-700">
                        View Report Details
                        <ArrowRight
                          size={16}
                          className="transition group-hover:translate-x-1"
                        />
                      </span>
                    </div>
                  </Link>
                );
              })}
            </div>
          </section>
        )}

        {/* Pagination */}
        {!isLoading && !error && totalPages > 1 && (
          <div className="mt-8 flex flex-col items-center justify-between gap-4 rounded-xl border border-slate-200 bg-white p-4 sm:flex-row">
            <p className="text-sm text-slate-500">
              Page <span className="font-bold text-slate-900">{currentPage + 1}</span>
              {" "}of{" "}
              <span className="font-bold text-slate-900">{totalPages}</span>
            </p>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => goToPage(currentPage - 1)}
                disabled={currentPage === 0}
                className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
              >
                <ChevronLeft size={17} />
                Previous
              </button>

              <button
                type="button"
                onClick={() => goToPage(currentPage + 1)}
                disabled={currentPage >= totalPages - 1}
                className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
              >
                Next
                <ChevronRight size={17} />
              </button>
            </div>
          </div>
        )}
      </div>
    </section>
  );
}

export default MyReportsPage;
