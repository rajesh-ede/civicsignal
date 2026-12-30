
import {
  ArrowLeft,
  RefreshCw,
  MapPin,
  CalendarDays,
  Hash,
  Building2,
  AlertCircle,
  ClipboardList,
  CheckCircle2,
  Clock,
  FileText,
} from "lucide-react";
import { Link, useParams } from "react-router-dom";
import useOfficerIssueDetails from "../hooks/useOfficerIssueDetails";
import AssignWorkerPanel from "../components/AssignWorkerPanel";
import ResolutionReviewPanel from "../components/ResolutionReviewPanel";

function formatDate(date) {
  if (!date) return "Not available";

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
    RESOLVED: "bg-green-100 text-green-700",
    IN_PROGRESS: "bg-blue-100 text-blue-700",
    ASSIGNED: "bg-indigo-100 text-indigo-700",
    REPORTED: "bg-yellow-100 text-yellow-700",
    UNDER_REVIEW: "bg-amber-100 text-amber-700",
    REJECTED: "bg-red-100 text-red-700",
    RESOLUTION_SUBMITTED: "bg-purple-100 text-purple-700",
  };

  return styles[status] || "bg-slate-100 text-slate-700";
}

function SectionCard({ title, icon: Icon, children }) {
  return (
    <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
      <div className="mb-5 flex items-center gap-3">
        <div className="rounded-xl bg-slate-100 p-2.5">
          <Icon size={20} className="text-slate-700" />
        </div>
        <h2 className="text-lg font-bold text-slate-900">{title}</h2>
      </div>

      {children}
    </section>
  );
}

function InfoItem({ label, value }) {
  return (
    <div>
      <p className="text-sm text-slate-500">{label}</p>
      <p className="mt-1 break-words font-semibold text-slate-800">
        {value || "Not available"}
      </p>
    </div>
  );
}

function OfficerIssueDetailsPage() {
  const { issueId } = useParams();

  const {
    issue,
    assignments,
    resolutions,
    isLoading,
    error,
    refreshIssueDetails,
  } = useOfficerIssueDetails(issueId);

  if (isLoading) {
    return (
      <div className="flex min-h-[60vh] items-center justify-center">
        <div className="text-center">
          <RefreshCw className="mx-auto animate-spin text-blue-600" size={32} />
          <p className="mt-3 text-slate-600">
            Loading issue details...
          </p>
        </div>
      </div>
    );
  }

  if (error || !issue) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12">
        <div className="rounded-2xl border border-red-200 bg-red-50 p-6">
          <AlertCircle className="mb-3 text-red-600" size={28} />
          <h2 className="text-lg font-bold text-red-800">
            Unable to load issue
          </h2>
          <p className="mt-2 text-sm text-red-700">
            {error || "Civic issue not found."}
          </p>

          <button
            onClick={refreshIssueDetails}
            className="mt-5 rounded-lg bg-red-600 px-4 py-2 text-sm font-semibold text-white hover:bg-red-700"
          >
            Try Again
          </button>
        </div>
      </div>
    );
  }

  const status = issue.status || "UNKNOWN";

  return (
    <div className="min-h-screen bg-slate-50 px-4 py-8 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-6xl">

        {/* Header */}
        <div className="mb-7 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <Link
              to="/officer/dashboard"
              className="mb-4 inline-flex items-center gap-2 text-sm font-semibold text-slate-600 hover:text-blue-600"
            >
              <ArrowLeft size={17} />
              Back to Dashboard
            </Link>

            <h1 className="text-2xl font-extrabold text-slate-900 sm:text-3xl">
              Civic Issue Details
            </h1>

            <p className="mt-1 text-sm text-slate-500">
              Review issue information and monitor its resolution progress.
            </p>
          </div>

          <button
            onClick={refreshIssueDetails}
            className="inline-flex items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-100"
          >
            <RefreshCw size={16} />
            Refresh
          </button>
        </div>

        {/* Issue Summary */}
        <div className="mb-6 rounded-2xl bg-slate-900 p-6 text-white shadow-lg sm:p-8">
          <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
            <div>
              <p className="text-sm font-medium text-slate-300">
                {issue.issueCode || "Civic Issue"}
              </p>

              <h2
  className="mt-2 text-2xl font-bold sm:text-3xl"
  style={{ color: "#F8FAFC" }}
>
  {issue.title || "Untitled Issue"}
</h2>

              <p className="mt-3 max-w-2xl text-sm leading-6 text-slate-300">
                {issue.description || "No description provided."}
              </p>
            </div>

            <span
              className={`w-fit rounded-full px-4 py-2 text-xs font-bold ${getStatusStyle(status)}`}
            >
              {status.replaceAll("_", " ")}
            </span>
          </div>

          <div className="mt-7 grid grid-cols-1 gap-4 border-t border-slate-700 pt-5 sm:grid-cols-3">
            <div>
              <p className="text-xs text-slate-400">Priority</p>
              <p className="mt-1 font-bold">{issue.priority || "N/A"}</p>
            </div>

            <div>
              <p className="text-xs text-slate-400">Department</p>
              <p className="mt-1 font-bold">
                {issue.departmentName || "N/A"}
              </p>
            </div>

            <div>
              <p className="text-xs text-slate-400">Category</p>
              <p className="mt-1 font-bold">
                {issue.categoryName || "N/A"}
              </p>
            </div>
          </div>
        </div>

        {/* Issue Information */}
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">

          <SectionCard title="Issue Information" icon={FileText}>
            <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">
              <InfoItem label="Issue Code" value={issue.issueCode} />
              <InfoItem label="Category Code" value={issue.categoryCode} />
              <InfoItem label="Department Code" value={issue.departmentCode} />
              <InfoItem label="Priority" value={issue.priority} />
              <InfoItem
                label="Created At"
                value={formatDate(issue.createdAt)}
              />
              <InfoItem
                label="Last Updated"
                value={formatDate(issue.updatedAt)}
              />
              <InfoItem
                label="Resolved At"
                value={formatDate(issue.resolvedAt)}
              />
            </div>
          </SectionCard>

          <SectionCard title="Location Information" icon={MapPin}>
            <div className="space-y-5">
              <InfoItem
                label="Location Description"
                value={issue.locationDescription}
              />

              <InfoItem
                label="Latitude"
                value={issue.latitude}
              />

              <InfoItem
                label="Longitude"
                value={issue.longitude}
              />

              {issue.latitude != null && issue.longitude != null && (
                <a
                  href={`https://www.google.com/maps?q=${issue.latitude},${issue.longitude}`}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex items-center gap-2 rounded-lg bg-blue-50 px-4 py-2.5 text-sm font-semibold text-blue-700 hover:bg-blue-100"
                >
                  <MapPin size={16} />
                  View Location on Google Maps
                </a>
              )}
            </div>
          </SectionCard>
        </div>
        {/* Assign Field Worker */}
        <div className="mt-6">
         <AssignWorkerPanel
             issue={issue}
              onAssigned={refreshIssueDetails}
             />
            </div>

        {/* Assignment History */}
        <div className="mt-6">
          <SectionCard title="Assignment History" icon={ClipboardList}>
            {assignments.length === 0 ? (
              <div className="py-8 text-center">
                <ClipboardList
                  size={34}
                  className="mx-auto text-slate-300"
                />
                <p className="mt-3 font-semibold text-slate-700">
                  No assignments yet
                </p>
                <p className="mt-1 text-sm text-slate-500">
                  This issue has not been assigned to a field worker.
                </p>
              </div>
            ) : (
              <div className="space-y-4">
                {assignments.map((assignment) => (
                  <div
                    key={assignment.id}
                    className="rounded-xl border border-slate-200 p-4"
                  >
                    <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
                      <p className="font-bold text-slate-800">
                        {assignment.fieldWorkerName ||
                          assignment.fieldWorkerFullName ||
                          "Field Worker"}
                      </p>

                      <span className="w-fit rounded-full bg-blue-50 px-3 py-1 text-xs font-bold text-blue-700">
                        {assignment.status || "UNKNOWN"}
                      </span>
                    </div>

                    <p className="mt-2 text-sm text-slate-500">
                      Assigned: {formatDate(assignment.assignedAt || assignment.createdAt)}
                    </p>

                    {assignment.notes && (
                      <p className="mt-2 text-sm text-slate-700">
                        {assignment.notes}
                      </p>
                    )}
                  </div>
                ))}
              </div>
            )}
          </SectionCard>
        </div>

        {/* Resolution History */}
        <div className="mt-6">
          <SectionCard title="Resolution History" icon={CheckCircle2}>
            {resolutions.length === 0 ? (
              <div className="py-8 text-center">
                <Clock size={34} className="mx-auto text-slate-300" />
                <p className="mt-3 font-semibold text-slate-700">
                  No resolutions submitted
                </p>
                <p className="mt-1 text-sm text-slate-500">
                  Resolution records will appear here when field workers submit their work.
                </p>
              </div>
            ) : (
              <div className="space-y-4">
                {resolutions.map((resolution) => (
                  <div
                    key={resolution.id}
                    className="rounded-xl border border-slate-200 p-4"
                  >
                    <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
                      <p className="font-bold text-slate-800">
                        Resolution #{resolution.id?.slice(0, 8) || "N/A"}
                      </p>

                      <span
                        className={`w-fit rounded-full px-3 py-1 text-xs font-bold ${getStatusStyle(resolution.status)}`}
                      >
                        {resolution.status || "UNKNOWN"}
                      </span>
                    </div>

                    <p className="mt-3 text-sm leading-6 text-slate-700">
                      {resolution.workDescription ||
                        resolution.description ||
                        "No work description available."}
                    </p>

                    <p className="mt-2 text-xs text-slate-500">
  Submitted: {formatDate(resolution.submittedAt || resolution.createdAt)}
</p>
                    <ResolutionReviewPanel
  resolution={resolution}
  onReviewed={refreshIssueDetails}
/>

                    {resolution.remarks && (
                      <p className="mt-2 text-sm text-slate-600">
                        Review remarks: {resolution.remarks}
                      </p>
                    )}
                  </div>
                ))}
              </div>
            )}
          </SectionCard>
        </div>

      </div>
    </div>
  );
}

export default OfficerIssueDetailsPage;
