
import { useCallback, useEffect, useState } from "react";
import {
  Activity,
  AlertCircle,
  ClipboardList,
  RefreshCw,
  Search,
  ArrowRight,
  Clock,
  CheckCircle2,
  Building2,
  Filter,
  FileText,
  Inbox,
  ArrowRightCircle,
} from "lucide-react";
import { Link } from "react-router-dom";
import useOfficerIssues from "../hooks/useOfficerIssues";
import officerService from "../services/officerService";

function getStatusStyle(status) {
  const styles = {
    REPORTED: "bg-slate-100 text-slate-700 ring-1 ring-slate-200",
    SUBMITTED: "bg-blue-50 text-blue-700 ring-1 ring-blue-200",
    UNDER_REVIEW: "bg-amber-50 text-amber-700 ring-1 ring-amber-200",
    LINKED: "bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200",
    ASSIGNED: "bg-indigo-50 text-indigo-700 ring-1 ring-indigo-200",
    IN_PROGRESS: "bg-blue-50 text-blue-700 ring-1 ring-blue-200",
    RESOLUTION_SUBMITTED: "bg-purple-50 text-purple-700 ring-1 ring-purple-200",
    RESOLVED: "bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200",
    REJECTED: "bg-red-50 text-red-700 ring-1 ring-red-200",
    REOPENED: "bg-orange-50 text-orange-700 ring-1 ring-orange-200",
  };

  return styles[status] || "bg-slate-100 text-slate-700";
}

function getPriorityStyle(priority) {
  const styles = {
    LOW: "bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200",
    MEDIUM: "bg-amber-50 text-amber-700 ring-1 ring-amber-200",
    HIGH: "bg-orange-50 text-orange-700 ring-1 ring-orange-200",
    CRITICAL: "bg-red-50 text-red-700 ring-1 ring-red-200",
  };

  return styles[priority] || "bg-slate-100 text-slate-700";
}

function formatLabel(value) {
  if (!value) return "N/A";

  return value
    .toLowerCase()
    .replaceAll("_", " ")
    .replace(/\b\w/g, (char) => char.toUpperCase());
}

function formatDate(date) {
  if (!date) return "N/A";

  return new Date(date).toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
}

function SummaryCard({ title, value, icon: Icon, iconStyle, subtitle }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md">
      <div className="flex items-center justify-between gap-3">
        <div>
          <p className="text-sm font-medium text-slate-500">{title}</p>
          <p className="mt-3 text-3xl font-bold tracking-tight text-slate-900">
            {value}
          </p>
          {subtitle && (
            <p className="mt-1 text-xs text-slate-400">{subtitle}</p>
          )}
        </div>

        <div className={`rounded-xl p-3 ${iconStyle}`}>
          <Icon size={23} />
        </div>
      </div>
    </div>
  );
}

function OfficerDashboard() {
  const {
    issues,
    isLoading,
    error,
    status,
    priority,
    currentPage,
    totalPages,
    totalElements,
    filterByStatus,
    filterByPriority,
    goToPage,
    refreshIssues,
  } = useOfficerIssues();

  // Incoming report state
  const [incomingReports, setIncomingReports] = useState([]);
  const [incomingTotal, setIncomingTotal] = useState(0);
  const [reportsLoading, setReportsLoading] = useState(true);
  const [reportsError, setReportsError] = useState("");
  const [convertingReportId, setConvertingReportId] = useState(null);
  const [reportSuccess, setReportSuccess] = useState("");

  const loadIncomingReports = useCallback(async () => {
    try {
      setReportsLoading(true);
      setReportsError("");

      const response = await officerService.getIncomingReports({
        page: 0,
        size: 20,
        sort: "createdAt,desc",
      });

      const reports = Array.isArray(response)
        ? response
        : response?.content || [];

      setIncomingReports(reports);
      setIncomingTotal(
        response?.totalElements ?? reports.length
      );
    } catch (err) {
      setReportsError(
        err.response?.data?.message ||
          "Unable to load incoming citizen reports."
      );
    } finally {
      setReportsLoading(false);
    }
  }, []);

  useEffect(() => {
    loadIncomingReports();
  }, [loadIncomingReports]);

  const handleConvertReport = async (reportId) => {
    try {
      setConvertingReportId(reportId);
      setReportsError("");
      setReportSuccess("");

      await officerService.convertReportToIssue(reportId);

      setReportSuccess(
        "Citizen report successfully converted into a civic issue."
      );

      await loadIncomingReports();
      await refreshIssues();
    } catch (err) {
      setReportsError(
        err.response?.data?.message ||
          "Unable to convert this report into a civic issue."
      );
    } finally {
      setConvertingReportId(null);
    }
  };

  const reportedCount = issues.filter(
    (issue) => issue.status === "REPORTED"
  ).length;

  const activeCount = issues.filter(
    (issue) =>
      issue.status === "ASSIGNED" ||
      issue.status === "IN_PROGRESS"
  ).length;

  const resolvedCount = issues.filter(
    (issue) => issue.status === "RESOLVED"
  ).length;

  return (
    <section className="min-h-screen bg-slate-50 px-4 py-7 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-7xl space-y-7">

        {/* Header */}
        <div className="flex flex-col gap-5 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <div className="inline-flex items-center gap-2 rounded-lg bg-blue-50 px-3 py-1.5 text-xs font-bold tracking-wider text-blue-700">
              <Building2 size={15} />
              DEPARTMENT OPERATIONS
            </div>

            <h1 className="mt-3 text-3xl font-bold tracking-tight text-slate-900 sm:text-4xl">
              Officer Dashboard
            </h1>

            <p className="mt-2 max-w-xl text-sm leading-6 text-slate-500">
              Monitor citizen reports, coordinate field assignments,
              and oversee resolution progress.
            </p>
          </div>

          <button
            onClick={() => {
              refreshIssues();
              loadIncomingReports();
            }}
            disabled={isLoading || reportsLoading}
            className="inline-flex min-h-11 items-center justify-center gap-2 self-start rounded-xl border border-slate-200 bg-white px-5 py-3 text-sm font-semibold text-slate-700 shadow-sm transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60 sm:self-auto"
          >
            <RefreshCw
              size={17}
              className={
                isLoading || reportsLoading ? "animate-spin" : ""
              }
            />
            Refresh Dashboard
          </button>
        </div>

        {/* Summary */}
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <SummaryCard
            title="Total Issues"
            value={totalElements}
            icon={ClipboardList}
            iconStyle="bg-blue-50 text-blue-700"
            subtitle="All matching records"
          />

          <SummaryCard
            title="Incoming Reports"
            value={incomingTotal}
            icon={Inbox}
            iconStyle="bg-amber-50 text-amber-700"
            subtitle="Awaiting issue conversion"
          />

          <SummaryCard
            title="Active Work"
            value={activeCount}
            icon={Activity}
            iconStyle="bg-indigo-50 text-indigo-700"
            subtitle="On current page"
          />

          <SummaryCard
            title="Resolved"
            value={resolvedCount}
            icon={CheckCircle2}
            iconStyle="bg-emerald-50 text-emerald-700"
            subtitle="On current page"
          />
        </div>

        {/* Incoming Citizen Reports */}
        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          <div className="flex flex-col gap-3 border-b border-slate-100 px-5 py-5 sm:flex-row sm:items-center sm:justify-between sm:px-6">
            <div>
              <div className="flex items-center gap-2">
                <div className="rounded-lg bg-amber-50 p-2 text-amber-700">
                  <Inbox size={19} />
                </div>

                <h2 className="text-lg font-bold text-slate-900">
                  Incoming Citizen Reports
                </h2>
              </div>

              <p className="mt-2 text-sm text-slate-500">
                Review citizen submissions and convert valid reports into
                departmental civic issues.
              </p>
            </div>

            <button
              onClick={loadIncomingReports}
              disabled={reportsLoading}
              className="inline-flex min-h-10 items-center justify-center gap-2 self-start rounded-xl border border-slate-200 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 disabled:opacity-50 sm:self-auto"
            >
              <RefreshCw
                size={15}
                className={reportsLoading ? "animate-spin" : ""}
              />
              Refresh Reports
            </button>
          </div>

          {reportSuccess && (
            <div className="mx-5 mt-5 flex items-start gap-3 rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-700 sm:mx-6">
              <CheckCircle2 size={19} className="mt-0.5 shrink-0" />
              <p>{reportSuccess}</p>
            </div>
          )}

          {reportsError && (
            <div className="mx-5 mt-5 flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700 sm:mx-6">
              <AlertCircle size={19} className="mt-0.5 shrink-0" />
              <p>{reportsError}</p>
            </div>
          )}

          {reportsLoading && (
            <div className="flex min-h-40 flex-col items-center justify-center">
              <RefreshCw size={27} className="animate-spin text-blue-700" />
              <p className="mt-3 text-sm font-medium text-slate-500">
                Loading incoming reports...
              </p>
            </div>
          )}

          {!reportsLoading && incomingReports.length > 0 && (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[700px] text-left">
                <thead className="bg-slate-50">
                  <tr className="text-xs font-bold uppercase tracking-wider text-slate-500">
                    <th className="px-5 py-4 sm:px-6">Report Category</th>
                    <th className="px-5 py-4">Report Status</th>
                    <th className="px-5 py-4">Submitted Date</th>
                    <th className="px-5 py-4 text-right">Action</th>
                  </tr>
                </thead>

                <tbody className="divide-y divide-slate-100">
                  {incomingReports.map((report) => (
                    <tr
                      key={report.id}
                      className="transition hover:bg-slate-50/80"
                    >
                      <td className="px-5 py-4 sm:px-6">
                        <p className="font-bold text-slate-900">
                          {report.categoryName ||
                            formatLabel(report.categoryCode)}
                        </p>

                        <p className="mt-1 text-xs text-slate-400">
                          Report ID: {report.id}
                        </p>
                      </td>

                      <td className="px-5 py-4">
                        <span
                          className={`inline-flex rounded-full px-3 py-1.5 text-[11px] font-bold ${getStatusStyle(report.status)}`}
                        >
                          {formatLabel(report.status)}
                        </span>
                      </td>

                      <td className="whitespace-nowrap px-5 py-4 text-sm text-slate-500">
                        {formatDate(report.createdAt)}
                      </td>

                      <td className="px-5 py-4 text-right">
                        <button
                          onClick={() => handleConvertReport(report.id)}
                          disabled={convertingReportId !== null}
                          className="inline-flex min-h-10 items-center justify-center gap-2 rounded-lg bg-blue-600 px-3 py-2 text-xs font-bold text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                          {convertingReportId === report.id ? (
                            <>
                              <RefreshCw
                                size={14}
                                className="animate-spin"
                              />
                              Converting...
                            </>
                          ) : (
                            <>
                              Convert to Issue
                              <ArrowRightCircle size={15} />
                            </>
                          )}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {!reportsLoading &&
            !reportsError &&
            incomingReports.length === 0 && (
              <div className="flex flex-col items-center justify-center px-5 py-12 text-center">
                <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-slate-100 text-slate-400">
                  <Inbox size={29} />
                </div>

                <h3 className="mt-4 font-bold text-slate-800">
                  No incoming reports
                </h3>

                <p className="mt-2 max-w-sm text-sm leading-6 text-slate-500">
                  There are currently no citizen reports awaiting review
                  for your department.
                </p>
              </div>
            )}
        </div>

        {/* Issue Management */}
        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">

          {/* Section Header */}
          <div className="border-b border-slate-100 px-5 py-5 sm:px-6">
            <div className="flex flex-col gap-5 lg:flex-row lg:items-center lg:justify-between">
              <div>
                <div className="flex items-center gap-2">
                  <div className="rounded-lg bg-blue-50 p-2 text-blue-700">
                    <FileText size={19} />
                  </div>

                  <h2 className="text-lg font-bold text-slate-900">
                    Civic Issue Management
                  </h2>
                </div>

                <p className="mt-2 text-sm text-slate-500">
                  Review issues and monitor departmental resolution activities.
                </p>
              </div>

              {/* Filters */}
              <div className="grid w-full grid-cols-1 gap-3 sm:grid-cols-2 lg:max-w-xl">
                <div>
                  <label
                    htmlFor="officer-status-filter"
                    className="mb-1.5 block text-xs font-semibold text-slate-600"
                  >
                    Issue Status
                  </label>

                  <div className="relative">
                    <Search
                      size={16}
                      className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400"
                    />

                    <select
                      id="officer-status-filter"
                      value={status}
                      onChange={(event) =>
                        filterByStatus(event.target.value)
                      }
                      className="min-h-11 w-full rounded-xl border border-slate-200 bg-white py-2.5 pl-9 pr-3 text-sm text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                    >
                      <option value="">All Statuses</option>
                      <option value="REPORTED">Reported</option>
                      <option value="UNDER_REVIEW">Under Review</option>
                      <option value="ASSIGNED">Assigned</option>
                      <option value="IN_PROGRESS">In Progress</option>
                      <option value="RESOLUTION_SUBMITTED">
                        Resolution Submitted
                      </option>
                      <option value="RESOLVED">Resolved</option>
                      <option value="REJECTED">Rejected</option>
                      <option value="REOPENED">Reopened</option>
                    </select>
                  </div>
                </div>

                <div>
                  <label
                    htmlFor="officer-priority-filter"
                    className="mb-1.5 block text-xs font-semibold text-slate-600"
                  >
                    Issue Priority
                  </label>

                  <select
                    id="officer-priority-filter"
                    value={priority}
                    onChange={(event) =>
                      filterByPriority(event.target.value)
                    }
                    className="min-h-11 w-full rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                  >
                    <option value="">All Priorities</option>
                    <option value="LOW">Low</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="HIGH">High</option>
                    <option value="CRITICAL">Critical</option>
                  </select>
                </div>
              </div>
            </div>
          </div>

          {/* Issue Error */}
          {error && (
            <div className="m-5 flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
              <AlertCircle size={20} className="mt-0.5 shrink-0" />
              <p>{error}</p>
            </div>
          )}

          {/* Loading */}
          {isLoading && (
            <div className="flex min-h-52 flex-col items-center justify-center">
              <RefreshCw
                size={29}
                className="animate-spin text-blue-700"
              />
              <p className="mt-3 text-sm font-medium text-slate-500">
                Loading departmental issues...
              </p>
            </div>
          )}

          {/* Issue Table */}
          {!isLoading && !error && issues.length > 0 && (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[850px] text-left">
                <thead className="bg-slate-50">
                  <tr className="text-xs font-bold uppercase tracking-wider text-slate-500">
                    <th className="px-5 py-4 sm:px-6">Issue Information</th>
                    <th className="px-5 py-4">Category</th>
                    <th className="px-5 py-4">Priority</th>
                    <th className="px-5 py-4">Status</th>
                    <th className="px-5 py-4">Reported Date</th>
                    <th className="px-5 py-4 text-right">Action</th>
                  </tr>
                </thead>

                <tbody className="divide-y divide-slate-100">
                  {issues.map((issue) => (
                    <tr
                      key={issue.id}
                      className="transition hover:bg-slate-50/80"
                    >
                      <td className="px-5 py-4 sm:px-6">
                        <p className="font-bold text-slate-900">
                          {issue.issueCode}
                        </p>

                        <p className="mt-1 max-w-xs truncate text-sm text-slate-500">
                          {issue.title}
                        </p>
                      </td>

                      <td className="px-5 py-4 text-sm text-slate-600">
                        {formatLabel(issue.categoryCode)}
                      </td>

                      <td className="px-5 py-4">
                        <span
                          className={`inline-flex rounded-full px-3 py-1.5 text-[11px] font-bold ${getPriorityStyle(issue.priority)}`}
                        >
                          {issue.priority}
                        </span>
                      </td>

                      <td className="px-5 py-4">
                        <span
                          className={`inline-flex rounded-full px-3 py-1.5 text-[11px] font-bold ${getStatusStyle(issue.status)}`}
                        >
                          {formatLabel(issue.status)}
                        </span>
                      </td>

                      <td className="whitespace-nowrap px-5 py-4 text-sm text-slate-500">
                        {formatDate(issue.createdAt)}
                      </td>

                      <td className="px-5 py-4 text-right">
                        <Link
                          to={`/officer/issues/${issue.id}`}
                          className="inline-flex min-h-9 items-center gap-1.5 rounded-lg bg-blue-50 px-3 py-2 text-xs font-bold text-blue-700 transition hover:bg-blue-100"
                        >
                          Review Issue
                          <ArrowRight size={15} />
                        </Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {/* Empty State */}
          {!isLoading && !error && issues.length === 0 && (
            <div className="flex flex-col items-center justify-center px-5 py-16 text-center">
              <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-slate-100 text-slate-400">
                <ClipboardList size={32} />
              </div>

              <h3 className="mt-4 font-bold text-slate-800">
                No civic issues found
              </h3>

              <p className="mt-2 max-w-sm text-sm leading-6 text-slate-500">
                There are no issues matching the selected filters. Try
                adjusting the status or priority.
              </p>
            </div>
          )}

          {/* Pagination */}
          {!isLoading && !error && totalPages > 0 && (
            <div className="flex flex-col gap-3 border-t border-slate-100 px-5 py-4 sm:flex-row sm:items-center sm:justify-between sm:px-6">
              <p className="text-sm text-slate-500">
                Page{" "}
                <span className="font-semibold text-slate-800">
                  {currentPage + 1}
                </span>{" "}
                of{" "}
                <span className="font-semibold text-slate-800">
                  {totalPages}
                </span>
                <span className="mx-2 text-slate-300">|</span>
                {totalElements} issues
              </p>

              <div className="flex gap-2">
                <button
                  onClick={() => goToPage(currentPage - 1)}
                  disabled={currentPage === 0}
                  className="inline-flex min-h-10 items-center gap-1 rounded-xl border border-slate-200 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                >
                  Previous
                </button>

                <button
                  onClick={() => goToPage(currentPage + 1)}
                  disabled={currentPage >= totalPages - 1}
                  className="inline-flex min-h-10 items-center gap-1 rounded-xl border border-slate-200 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                >
                  Next
                  <ArrowRight size={15} />
                </button>
              </div>
            </div>
          )}
        </div>

        {/* Operational Information */}
        <div className="flex items-start gap-3 rounded-2xl border border-blue-100 bg-blue-50/60 p-5">
          <Filter size={20} className="mt-0.5 shrink-0 text-blue-700" />

          <div>
            <h3 className="text-sm font-bold text-slate-800">
              Department Operations
            </h3>

            <p className="mt-1 text-xs leading-5 text-slate-600">
              Review incoming citizen reports, convert valid reports into
              civic issues, assign eligible field workers, and evaluate
              submitted resolutions.
            </p>
          </div>
        </div>
      </div>
    </section>
  );
}

export default OfficerDashboard;
