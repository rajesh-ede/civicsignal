
import { useState } from "react";
import {
  ClipboardList,
  CheckCircle2,
  Clock,
  PlayCircle,
  RefreshCw,
  AlertCircle,
  CalendarDays,
  HardHat,
  Send,
  X,
  MapPin,
  ArrowRight,
  FileCheck2,
} from "lucide-react";

import useWorkerAssignments from "../hooks/useWorkerAssignments";
import workerService from "../services/workerService";

function getStatusStyle(status) {
  const styles = {
    ASSIGNED: "bg-amber-50 text-amber-700 border-amber-200",
    ACCEPTED: "bg-blue-50 text-blue-700 border-blue-200",
    IN_PROGRESS: "bg-indigo-50 text-indigo-700 border-indigo-200",
    COMPLETED: "bg-green-50 text-green-700 border-green-200",
    CANCELLED: "bg-red-50 text-red-700 border-red-200",
  };

  return styles[status] || "bg-slate-100 text-slate-700 border-slate-200";
}

function formatDate(date) {
  if (!date) return "Not available";

  return new Date(date).toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
}

function StatCard({ title, value, icon: Icon, color, description }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:shadow-md">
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

function WorkerDashboard() {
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
    refreshAssignments,
  } = useWorkerAssignments();

  const [actionLoading, setActionLoading] = useState("");
  const [actionError, setActionError] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [resolutionAssignmentId, setResolutionAssignmentId] = useState("");
  const [workDescription, setWorkDescription] = useState("");
  const [submittedResolutionIds, setSubmittedResolutionIds] = useState([]);

  const assignedCount = assignments.filter(
    (item) => item.status === "ASSIGNED"
  ).length;

  const activeCount = assignments.filter(
    (item) =>
      item.status === "ACCEPTED" || item.status === "IN_PROGRESS"
  ).length;

  const completedCount = assignments.filter(
    (item) => item.status === "COMPLETED"
  ).length;

  const handleStatusUpdate = async (assignmentId, newStatus) => {
    try {
      setActionLoading(assignmentId);
      setActionError("");
      setSuccessMessage("");

      await workerService.updateAssignmentStatus(assignmentId, newStatus);

      setSuccessMessage(
        newStatus === "ACCEPTED"
          ? "Assignment accepted successfully."
          : "Work started successfully."
      );

      await refreshAssignments();
    } catch (err) {
      setActionError(
        err.response?.data?.message ||
          "Unable to update assignment status."
      );
    } finally {
      setActionLoading("");
    }
  };

  const handleResolutionSubmit = async (event) => {
    event.preventDefault();

    if (workDescription.trim().length < 5) {
      setActionError(
        "Please enter at least 5 characters describing the work."
      );
      return;
    }

    try {
      setActionLoading(resolutionAssignmentId);
      setActionError("");
      setSuccessMessage("");

      await workerService.submitResolution(
        resolutionAssignmentId,
        workDescription.trim()
      );

      setSubmittedResolutionIds((previous) => [
        ...previous,
        resolutionAssignmentId,
      ]);

      setSuccessMessage(
        "Resolution submitted successfully. Waiting for officer review."
      );

      setWorkDescription("");
      setResolutionAssignmentId("");
    } catch (err) {
      setActionError(
        err.response?.data?.message ||
          "Unable to submit resolution. Please try again."
      );
    } finally {
      setActionLoading("");
    }
  };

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
              My Work Dashboard
            </h1>

            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-600 sm:text-base">
              Manage your assigned civic issues, track your progress, and
              submit completed work for officer review.
            </p>
          </div>

          <button
            onClick={refreshAssignments}
            disabled={isLoading}
            className="inline-flex items-center justify-center gap-2 rounded-xl bg-blue-700 px-5 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-blue-800 disabled:cursor-not-allowed disabled:opacity-60"
          >
            <RefreshCw
              size={17}
              className={isLoading ? "animate-spin" : ""}
            />
            Refresh Assignments
          </button>
        </section>

        {/* Statistics */}
        <section>
          <div className="mb-4">
            <h2 className="text-lg font-bold text-slate-900">
              Work Overview
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              A summary of your current assignment activity.
            </p>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard
              title="Total Assignments"
              value={totalElements}
              icon={ClipboardList}
              color="bg-blue-50 text-blue-700"
              description="All your assignments"
            />

            <StatCard
              title="Awaiting Action"
              value={assignedCount}
              icon={Clock}
              color="bg-amber-50 text-amber-700"
              description="Ready to be accepted"
            />

            <StatCard
              title="Active Work"
              value={activeCount}
              icon={PlayCircle}
              color="bg-indigo-50 text-indigo-700"
              description="Accepted or in progress"
            />

            <StatCard
              title="Completed"
              value={completedCount}
              icon={CheckCircle2}
              color="bg-green-50 text-green-700"
              description="Completed assignments"
            />
          </div>
        </section>

        {/* Feedback Messages */}
        {successMessage && (
          <div className="flex items-start gap-3 rounded-xl border border-green-200 bg-green-50 p-4 text-green-800">
            <CheckCircle2 size={20} className="mt-0.5 shrink-0" />
            <p className="text-sm font-medium">{successMessage}</p>
          </div>
        )}

        {actionError && (
          <div className="flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-red-800">
            <AlertCircle size={20} className="mt-0.5 shrink-0" />
            <p className="text-sm">{actionError}</p>
          </div>
        )}

        {/* Assignments Section */}
        <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">

          {/* Section Header */}
          <div className="flex flex-col gap-4 border-b border-slate-200 p-5 sm:p-6 lg:flex-row lg:items-center lg:justify-between">
            <div>
              <div className="flex items-center gap-2">
                <div className="rounded-lg bg-blue-50 p-2 text-blue-700">
                  <ClipboardList size={19} />
                </div>

                <h2 className="text-xl font-bold text-slate-900">
                  My Assignments
                </h2>
              </div>

              <p className="mt-2 text-sm text-slate-500">
                Review and manage civic issues assigned by your department officer.
              </p>
            </div>

            <div className="w-full sm:w-56">
              <label
                htmlFor="assignmentStatus"
                className="mb-1.5 block text-xs font-semibold text-slate-600"
              >
                Filter by status
              </label>

              <select
                id="assignmentStatus"
                value={status}
                onChange={(event) => filterByStatus(event.target.value)}
                className="w-full rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
              >
                <option value="">All Assignments</option>
                <option value="ASSIGNED">Assigned</option>
                <option value="ACCEPTED">Accepted</option>
                <option value="IN_PROGRESS">In Progress</option>
                <option value="COMPLETED">Completed</option>
                <option value="CANCELLED">Cancelled</option>
              </select>
            </div>
          </div>

          {/* API Error */}
          {error && (
            <div className="m-5 flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-red-700">
              <AlertCircle size={20} className="mt-0.5 shrink-0" />
              <p className="text-sm">{error}</p>
            </div>
          )}

          {/* Loading */}
          {isLoading ? (
            <div className="flex min-h-64 flex-col items-center justify-center">
              <RefreshCw className="animate-spin text-blue-700" size={30} />
              <p className="mt-3 text-sm text-slate-500">
                Loading your assignments...
              </p>
            </div>
          ) : assignments.length === 0 ? (
            /* Empty State */
            <div className="px-5 py-16 text-center">
              <div className="mx-auto flex size-16 items-center justify-center rounded-2xl bg-slate-100">
                <ClipboardList size={30} className="text-slate-400" />
              </div>

              <h3 className="mt-5 text-lg font-bold text-slate-800">
                No assignments found
              </h3>

              <p className="mx-auto mt-2 max-w-md text-sm leading-6 text-slate-500">
                Your assigned civic issues will appear here when your
                department officer assigns work to you.
              </p>

              <button
                onClick={refreshAssignments}
                className="mt-5 inline-flex items-center gap-2 rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50"
              >
                <RefreshCw size={15} />
                Refresh
              </button>
            </div>
          ) : (
            /* Assignment Items */
            <div className="divide-y divide-slate-100">
              {assignments.map((assignment) => (
                <article
                  key={assignment.id}
                  className="p-5 transition hover:bg-slate-50/70 sm:p-6"
                >
                  <div className="space-y-5">

                    {/* Assignment Title and Status */}
                    <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                      <div className="min-w-0">
                        <div className="flex flex-wrap items-center gap-2">
                          <h3 className="text-base font-bold text-slate-900 sm:text-lg">
                            Civic Issue: {assignment.civicIssueCode}
                          </h3>
                        </div>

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

                    {/* Assignment Timeline */}
                    <div className="grid grid-cols-1 gap-3 rounded-xl bg-slate-50 p-4 sm:grid-cols-3">
                      <div className="flex items-start gap-2.5">
                        <CalendarDays
                          size={17}
                          className="mt-0.5 shrink-0 text-blue-600"
                        />
                        <div>
                          <p className="text-xs text-slate-500">Assigned on</p>
                          <p className="mt-1 text-sm font-semibold text-slate-800">
                            {formatDate(assignment.assignedAt)}
                          </p>
                        </div>
                      </div>

                      <div className="flex items-start gap-2.5">
                        <PlayCircle
                          size={17}
                          className="mt-0.5 shrink-0 text-indigo-600"
                        />
                        <div>
                          <p className="text-xs text-slate-500">Started on</p>
                          <p className="mt-1 text-sm font-semibold text-slate-800">
                            {formatDate(assignment.startedAt)}
                          </p>
                        </div>
                      </div>

                      <div className="flex items-start gap-2.5">
                        <CheckCircle2
                          size={17}
                          className="mt-0.5 shrink-0 text-green-600"
                        />
                        <div>
                          <p className="text-xs text-slate-500">Completed on</p>
                          <p className="mt-1 text-sm font-semibold text-slate-800">
                            {formatDate(assignment.completedAt)}
                          </p>
                        </div>
                      </div>
                    </div>

                    {/* Officer Notes */}
                    {assignment.notes && (
                      <div className="rounded-xl border border-blue-100 bg-blue-50/60 p-4">
                        <p className="text-xs font-bold uppercase tracking-wide text-blue-700">
                          Officer Instructions
                        </p>
                        <p className="mt-2 text-sm leading-6 text-slate-700">
                          {assignment.notes}
                        </p>
                      </div>
                    )}

                    {/* Assignment Actions */}
                    <div className="flex flex-wrap items-center gap-3">

                      {assignment.status === "ASSIGNED" && (
                        <button
                          onClick={() =>
                            handleStatusUpdate(assignment.id, "ACCEPTED")
                          }
                          disabled={actionLoading === assignment.id}
                          className="inline-flex items-center gap-2 rounded-xl bg-blue-700 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-blue-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                          {actionLoading === assignment.id ? (
                            <RefreshCw size={16} className="animate-spin" />
                          ) : (
                            <CheckCircle2 size={16} />
                          )}
                          {actionLoading === assignment.id
                            ? "Processing..."
                            : "Accept Assignment"}
                        </button>
                      )}

                      {assignment.status === "ACCEPTED" && (
                        <button
                          onClick={() =>
                            handleStatusUpdate(assignment.id, "IN_PROGRESS")
                          }
                          disabled={actionLoading === assignment.id}
                          className="inline-flex items-center gap-2 rounded-xl bg-indigo-700 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                          {actionLoading === assignment.id ? (
                            <RefreshCw size={16} className="animate-spin" />
                          ) : (
                            <PlayCircle size={16} />
                          )}
                          {actionLoading === assignment.id
                            ? "Processing..."
                            : "Start Work"}
                        </button>
                      )}

                      {assignment.status === "IN_PROGRESS" &&
                        !submittedResolutionIds.includes(assignment.id) && (
                          <button
                            onClick={() => {
                              setResolutionAssignmentId(assignment.id);
                              setWorkDescription("");
                              setActionError("");
                              setSuccessMessage("");
                            }}
                            className="inline-flex items-center gap-2 rounded-xl bg-green-700 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-green-800"
                          >
                            <Send size={16} />
                            Submit Resolution
                          </button>
                        )}

                      {submittedResolutionIds.includes(assignment.id) && (
                        <div className="inline-flex items-center gap-2 rounded-xl border border-green-200 bg-green-50 px-4 py-2.5 text-sm font-semibold text-green-700">
                          <FileCheck2 size={17} />
                          Resolution submitted — Awaiting review
                        </div>
                      )}

                      {assignment.status === "COMPLETED" && (
                        <div className="inline-flex items-center gap-2 text-sm font-semibold text-green-700">
                          <CheckCircle2 size={17} />
                          Assignment completed
                        </div>
                      )}
                    </div>

                    {/* Resolution Form */}
                    {resolutionAssignmentId === assignment.id && (
                      <form
                        onSubmit={handleResolutionSubmit}
                        className="space-y-4 rounded-2xl border border-green-200 bg-green-50/70 p-4 sm:p-5"
                      >
                        <div className="flex items-start justify-between gap-3">
                          <div>
                            <div className="flex items-center gap-2">
                              <div className="rounded-lg bg-green-100 p-2 text-green-700">
                                <FileCheck2 size={18} />
                              </div>

                              <h4 className="font-bold text-green-900">
                                Submit Work Resolution
                              </h4>
                            </div>

                            <p className="mt-2 text-xs leading-5 text-green-800">
                              Describe the repair or maintenance work completed
                              for this civic issue.
                            </p>
                          </div>

                          <button
                            type="button"
                            onClick={() => {
                              setResolutionAssignmentId("");
                              setWorkDescription("");
                            }}
                            className="rounded-lg p-2 text-slate-500 transition hover:bg-white hover:text-slate-800"
                            aria-label="Close resolution form"
                          >
                            <X size={19} />
                          </button>
                        </div>

                        <div>
                          <label
                            htmlFor={`workDescription-${assignment.id}`}
                            className="mb-2 block text-sm font-semibold text-slate-700"
                          >
                            Work completed
                          </label>

                          <textarea
                            id={`workDescription-${assignment.id}`}
                            value={workDescription}
                            onChange={(event) =>
                              setWorkDescription(event.target.value)
                            }
                            rows={4}
                            minLength={5}
                            maxLength={4000}
                            required
                            placeholder="Describe the repair work, materials used and the final condition of the civic issue..."
                            className="w-full resize-y rounded-xl border border-slate-300 bg-white p-3 text-sm text-slate-800 outline-none transition placeholder:text-slate-400 focus:border-green-600 focus:ring-2 focus:ring-green-100"
                          />

                          <p className="mt-1 text-right text-xs text-slate-500">
                            {workDescription.length}/4000 characters
                          </p>
                        </div>

                        <button
                          type="submit"
                          disabled={actionLoading === assignment.id}
                          className="inline-flex items-center justify-center gap-2 rounded-xl bg-green-700 px-5 py-3 text-sm font-semibold text-white transition hover:bg-green-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                          {actionLoading === assignment.id ? (
                            <RefreshCw size={16} className="animate-spin" />
                          ) : (
                            <Send size={16} />
                          )}

                          {actionLoading === assignment.id
                            ? "Submitting..."
                            : "Submit for Officer Review"}
                        </button>
                      </form>
                    )}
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
                  className="inline-flex items-center gap-2 rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                >
                  Previous
                </button>

                <button
                  onClick={() => goToPage(currentPage + 1)}
                  disabled={currentPage >= totalPages - 1}
                  className="inline-flex items-center gap-2 rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                >
                  Next
                  <ArrowRight size={15} />
                </button>
              </div>
            </div>
          )}
        </section>

        {/* Guidance Panel */}
        <section className="rounded-2xl border border-blue-100 bg-blue-50/60 p-5 sm:p-6">
          <div className="flex items-start gap-3">
            <div className="rounded-xl bg-blue-100 p-2.5 text-blue-700">
              <MapPin size={20} />
            </div>

            <div>
              <h3 className="font-bold text-slate-900">
                Work Process Reminder
              </h3>

              <p className="mt-2 text-sm leading-6 text-slate-600">
                Accept your assignment, start the work, and submit a clear
                resolution report once the civic issue has been addressed.
                Your department officer will review the submitted resolution
                before the issue is marked as resolved.
              </p>
            </div>
          </div>
        </section>
      </div>
    </div>
  );
}

export default WorkerDashboard;
