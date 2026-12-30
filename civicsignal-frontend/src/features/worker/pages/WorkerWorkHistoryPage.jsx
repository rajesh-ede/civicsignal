
import {
  ClipboardList,
  CheckCircle2,
  XCircle,
  CalendarDays,
  RefreshCw,
  AlertCircle,
  HardHat,
  Clock3,
  FileText,
} from "lucide-react";

import useWorkerWorkHistory from "../hooks/useWorkerWorkHistory";

function getStatusStyle(status) {
  const styles = {
    COMPLETED: "border-green-200 bg-green-50 text-green-700",
    CANCELLED: "border-red-200 bg-red-50 text-red-700",
  };

  return styles[status] || "border-slate-200 bg-slate-100 text-slate-700";
}

function formatDate(date) {
  if (!date) return "Not available";

  const parsedDate = new Date(date);

  if (Number.isNaN(parsedDate.getTime())) {
    return "Not available";
  }

  return parsedDate.toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
}

function SummaryCard({ title, value, description, icon: Icon, color }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-sm font-medium text-slate-500">{title}</p>
          <p className="mt-2 text-3xl font-bold text-slate-900">{value}</p>
          <p className="mt-1 text-xs text-slate-500">{description}</p>
        </div>

        <div className={`rounded-xl p-3 ${color}`}>
          <Icon size={22} />
        </div>
      </div>
    </div>
  );
}

function WorkerWorkHistoryPage() {
  const {
    assignments,
    isLoading,
    error,
    status,
    currentPage,
    totalPages,
    totalElements,
    filterByStatus,
    goToPage,
    refreshWorkHistory,
  } = useWorkerWorkHistory();

  const completedCount = assignments.filter(
    (item) => item.status === "COMPLETED"
  ).length;

  const cancelledCount = assignments.filter(
    (item) => item.status === "CANCELLED"
  ).length;

  return (
    <div className="min-h-screen bg-slate-50 px-4 py-8 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-7xl space-y-8">

        {/* Page Header */}
        <section className="flex flex-col gap-5 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <div className="inline-flex items-center gap-2 rounded-full border border-blue-100 bg-blue-50 px-3 py-1.5 text-xs font-bold tracking-wide text-blue-700">
              <HardHat size={16} />
              FIELD WORKER PORTAL
            </div>

            <h1 className="mt-4 text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
              My Work History
            </h1>

            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-600 sm:text-base">
              Review your previously completed and cancelled assignments
              and keep track of your work record.
            </p>
          </div>

          <button
            onClick={refreshWorkHistory}
            disabled={isLoading}
            className="inline-flex items-center justify-center gap-2 rounded-xl bg-blue-700 px-5 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-blue-800 disabled:cursor-not-allowed disabled:opacity-60"
          >
            <RefreshCw
              size={17}
              className={isLoading ? "animate-spin" : ""}
            />
            Refresh History
          </button>
        </section>

        {/* Summary */}
        <section>
          <div className="mb-4">
            <h2 className="text-lg font-bold text-slate-900">
              Historical Overview
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              A summary of the historical assignments on this page.
            </p>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
            <SummaryCard
              title="History Records"
              value={totalElements}
              description="Records reported by the API"
              icon={ClipboardList}
              color="bg-blue-50 text-blue-700"
            />

            <SummaryCard
              title="Completed"
              value={completedCount}
              description="Completed assignments shown"
              icon={CheckCircle2}
              color="bg-green-50 text-green-700"
            />

            <SummaryCard
              title="Cancelled"
              value={cancelledCount}
              description="Cancelled assignments shown"
              icon={XCircle}
              color="bg-red-50 text-red-700"
            />
          </div>
        </section>

        {/* History Section */}
        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">

          {/* Section Header */}
          <div className="flex flex-col gap-4 border-b border-slate-200 p-5 sm:p-6 lg:flex-row lg:items-center lg:justify-between">
            <div>
              <div className="flex items-center gap-2">
                <div className="rounded-lg bg-blue-50 p-2 text-blue-700">
                  <Clock3 size={19} />
                </div>

                <h2 className="text-xl font-bold text-slate-900">
                  Assignment Records
                </h2>
              </div>

              <p className="mt-2 text-sm text-slate-500">
                Your previous work and assignment outcomes.
              </p>
            </div>

            <div className="w-full sm:w-56">
              <label
                htmlFor="historyStatus"
                className="mb-1.5 block text-xs font-semibold text-slate-600"
              >
                Filter by status
              </label>

              <select
                id="historyStatus"
                value={status}
                onChange={(event) => filterByStatus(event.target.value)}
                className="w-full rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
              >
                <option value="">All History</option>
                <option value="COMPLETED">Completed</option>
                <option value="CANCELLED">Cancelled</option>
              </select>
            </div>
          </div>

          {/* Error */}
          {error && (
            <div className="m-5 flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-red-700">
              <AlertCircle size={20} className="mt-0.5 shrink-0" />
              <p className="text-sm">{error}</p>
            </div>
          )}

          {/* Loading */}
          {isLoading ? (
            <div className="flex min-h-64 flex-col items-center justify-center">
              <RefreshCw
                className="animate-spin text-blue-700"
                size={30}
              />
              <p className="mt-3 text-sm text-slate-500">
                Loading your work history...
              </p>
            </div>
          ) : assignments.length === 0 ? (
            /* Empty State */
            <div className="px-5 py-16 text-center">
              <div className="mx-auto flex size-16 items-center justify-center rounded-2xl bg-slate-100">
                <ClipboardList size={30} className="text-slate-400" />
              </div>

              <h3 className="mt-5 text-lg font-bold text-slate-800">
                No work history found
              </h3>

              <p className="mx-auto mt-2 max-w-md text-sm leading-6 text-slate-500">
                Completed and cancelled assignments will appear here
                once you have historical work records.
              </p>

              <button
                onClick={refreshWorkHistory}
                className="mt-5 inline-flex items-center gap-2 rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50"
              >
                <RefreshCw size={15} />
                Refresh
              </button>
            </div>
          ) : (
            /* History Records */
            <div className="divide-y divide-slate-100">
              {assignments.map((assignment) => (
                <article
                  key={assignment.id}
                  className="p-5 transition hover:bg-slate-50/70 sm:p-6"
                >
                  <div className="space-y-5">

                    {/* Title and Status */}
                    <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                      <div className="min-w-0">
                        <h3 className="text-base font-bold text-slate-900 sm:text-lg">
                          Civic Issue: {assignment.civicIssueCode || "Not available"}
                        </h3>

                        <p className="mt-2 break-all text-xs text-slate-400">
                          Assignment ID: {assignment.id}
                        </p>
                      </div>

                      <span
                        className={`w-fit shrink-0 rounded-full border px-3 py-1.5 text-xs font-bold ${getStatusStyle(
                          assignment.status
                        )}`}
                      >
                        {(assignment.status || "UNKNOWN").replace(/_/g, " ")}
                      </span>
                    </div>

                    {/* Dates */}
                    <div className="grid grid-cols-1 gap-3 rounded-xl bg-slate-50 p-4 sm:grid-cols-3">
                      <div className="flex items-start gap-2.5">
                        <CalendarDays
                          size={17}
                          className="mt-0.5 shrink-0 text-blue-600"
                        />
                        <div>
                          <p className="text-xs text-slate-500">
                            Assigned on
                          </p>
                          <p className="mt-1 text-sm font-semibold text-slate-800">
                            {formatDate(assignment.assignedAt)}
                          </p>
                        </div>
                      </div>

                      <div className="flex items-start gap-2.5">
                        <Clock3
                          size={17}
                          className="mt-0.5 shrink-0 text-indigo-600"
                        />
                        <div>
                          <p className="text-xs text-slate-500">
                            Started on
                          </p>
                          <p className="mt-1 text-sm font-semibold text-slate-800">
                            {formatDate(assignment.startedAt)}
                          </p>
                        </div>
                      </div>

                      <div className="flex items-start gap-2.5">
                        {assignment.status === "COMPLETED" ? (
                          <CheckCircle2
                            size={17}
                            className="mt-0.5 shrink-0 text-green-600"
                          />
                        ) : (
                          <XCircle
                            size={17}
                            className="mt-0.5 shrink-0 text-red-600"
                          />
                        )}

                        <div>
                          <p className="text-xs text-slate-500">
                            {assignment.status === "COMPLETED"
                              ? "Completed on"
                              : "Ended on"}
                          </p>
                          <p className="mt-1 text-sm font-semibold text-slate-800">
                            {formatDate(assignment.completedAt)}
                          </p>
                        </div>
                      </div>
                    </div>

                    {/* Officer Notes */}
                    {assignment.notes && (
                      <div className="rounded-xl border border-blue-100 bg-blue-50/60 p-4">
                        <div className="flex items-center gap-2">
                          <FileText size={16} className="text-blue-700" />
                          <p className="text-xs font-bold uppercase tracking-wide text-blue-700">
                            Officer Instructions
                          </p>
                        </div>

                        <p className="mt-2 text-sm leading-6 text-slate-700">
                          {assignment.notes}
                        </p>
                      </div>
                    )}

                    {/* Final Status */}
                    <div
                      className={`flex items-start gap-2 rounded-xl p-3 text-sm font-medium ${
                        assignment.status === "COMPLETED"
                          ? "bg-green-50 text-green-800"
                          : "bg-red-50 text-red-800"
                      }`}
                    >
                      {assignment.status === "COMPLETED" ? (
                        <CheckCircle2 size={18} className="mt-0.5 shrink-0" />
                      ) : (
                        <XCircle size={18} className="mt-0.5 shrink-0" />
                      )}

                      <p>
                        {assignment.status === "COMPLETED"
                          ? "This assignment was completed."
                          : "This assignment was cancelled."}
                      </p>
                    </div>
                  </div>
                </article>
              ))}
            </div>
          )}

          {/* Pagination */}
          {!isLoading && totalPages > 1 && (
            <div className="flex flex-col gap-3 border-t border-slate-200 px-5 py-4 sm:flex-row sm:items-center sm:justify-between sm:px-6">
              <p className="text-sm text-slate-500">
                Page{" "}
                <span className="font-semibold text-slate-800">
                  {currentPage + 1}
                </span>{" "}
                of{" "}
                <span className="font-semibold text-slate-800">
                  {totalPages}
                </span>
              </p>

              <div className="flex gap-2">
                <button
                  onClick={() => goToPage(currentPage - 1)}
                  disabled={currentPage === 0}
                  className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                >
                  Previous
                </button>

                <button
                  onClick={() => goToPage(currentPage + 1)}
                  disabled={currentPage >= totalPages - 1}
                  className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                >
                  Next
                </button>
              </div>
            </div>
          )}
        </section>

        {/* Guidance */}
        <section className="rounded-2xl border border-blue-100 bg-blue-50/60 p-5 sm:p-6">
          <div className="flex items-start gap-3">
            <div className="rounded-xl bg-blue-100 p-2.5 text-blue-700">
              <CheckCircle2 size={20} />
            </div>

            <div>
              <h3 className="font-bold text-slate-900">
                Your Work Matters
              </h3>

              <p className="mt-2 text-sm leading-6 text-slate-600">
                Every completed civic assignment contributes to improving
                your community. Keep your work records available for
                reference and accountability.
              </p>
            </div>
          </div>
        </section>
      </div>
    </div>
  );
}

export default WorkerWorkHistoryPage;
