
import {
  ArrowLeft,
  CalendarDays,
  MapPin,
  FileText,
  Image as ImageIcon,
  Download,
  RefreshCw,
  AlertCircle,
  CheckCircle2,
  Clock,
  Hash,
  Building2,
  ClipboardList,
} from "lucide-react";
import { Link, useParams } from "react-router-dom";
import { useEffect, useState } from "react";
import useReportDetails from "../hooks/useReportDetails";
import reportService from "../services/reportService";
import ReportLocationMap from "../../../components/common/ReportLocationMap";

function formatDate(date) {
  if (!date) return "Not available";

  const parsedDate = new Date(date);

  if (Number.isNaN(parsedDate.getTime())) return "Not available";

  return parsedDate.toLocaleString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function formatStatus(status) {
  if (!status) return "Awaiting issue linkage";

  return status
    .replaceAll("_", " ")
    .toLowerCase()
    .replace(/\b\w/g, (char) => char.toUpperCase());
}

function getStatusStyle(status) {
  const styles = {
    SUBMITTED: "bg-blue-50 text-blue-700 ring-blue-200",
    UNDER_REVIEW: "bg-amber-50 text-amber-700 ring-amber-200",
    LINKED: "bg-indigo-50 text-indigo-700 ring-indigo-200",
    OPEN: "bg-blue-50 text-blue-700 ring-blue-200",
    ASSIGNED: "bg-purple-50 text-purple-700 ring-purple-200",
    IN_PROGRESS: "bg-amber-50 text-amber-700 ring-amber-200",
    RESOLVED: "bg-emerald-50 text-emerald-700 ring-emerald-200",
    CLOSED: "bg-slate-100 text-slate-700 ring-slate-200",
    REJECTED: "bg-red-50 text-red-700 ring-red-200",
  };

  return styles[status] || "bg-slate-100 text-slate-700 ring-slate-200";
}

function SectionHeading({ icon: Icon, title, description }) {
  return (
    <div className="mb-5">
      <h2 className="flex items-center gap-2 text-base font-bold text-slate-900 sm:text-lg">
        <Icon size={19} className="text-blue-700" />
        {title}
      </h2>
      {description && (
        <p className="mt-1 text-sm leading-6 text-slate-500">
          {description}
        </p>
      )}
    </div>
  );
}

function DetailItem({ icon: Icon, label, children }) {
  return (
    <div className="flex items-start gap-3">
      <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-slate-100 text-slate-600">
        <Icon size={17} />
      </div>

      <div className="min-w-0">
        <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
          {label}
        </p>
        <div className="mt-1 break-words text-sm font-semibold leading-6 text-slate-800">
          {children || "Not available"}
        </div>
      </div>
    </div>
  );
}

function AttachmentCard({ reportId, attachment }) {
  const [imageUrl, setImageUrl] = useState("");
  const [imageError, setImageError] = useState(false);
  const [isDownloading, setIsDownloading] = useState(false);

  const isImage = attachment.contentType?.startsWith("image/");

  useEffect(() => {
    if (!isImage) return;

    let objectUrl;

    const loadImage = async () => {
      try {
        const blob = await reportService.downloadAttachment(
          reportId,
          attachment.id
        );

        objectUrl = URL.createObjectURL(blob);
        setImageUrl(objectUrl);
      } catch {
        setImageError(true);
      }
    };

    loadImage();

    return () => {
      if (objectUrl) {
        URL.revokeObjectURL(objectUrl);
      }
    };
  }, [reportId, attachment.id, isImage]);

  const handleDownload = async () => {
    try {
      setIsDownloading(true);

      const blob = await reportService.downloadAttachment(
        reportId,
        attachment.id
      );

      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");

      link.href = url;
      link.download = attachment.originalFilename || "report-attachment";

      document.body.appendChild(link);
      link.click();
      link.remove();

      URL.revokeObjectURL(url);
    } catch {
      alert("Unable to download this attachment. Please try again.");
    } finally {
      setIsDownloading(false);
    }
  };

  return (
    <div className="group overflow-hidden rounded-xl border border-slate-200 bg-white transition hover:border-blue-200 hover:shadow-sm">
      {isImage && imageUrl && (
        <div className="overflow-hidden bg-slate-100">
          <img
            src={imageUrl}
            alt={attachment.originalFilename || "Report attachment"}
            className="h-52 w-full object-cover transition duration-300 group-hover:scale-[1.02]"
          />
        </div>
      )}

      {isImage && !imageUrl && (
        <div className="flex h-40 items-center justify-center bg-slate-50">
          {imageError ? (
            <p className="px-4 text-sm text-slate-500">
              Unable to load image preview.
            </p>
          ) : (
            <RefreshCw
              className="animate-spin text-blue-600"
              size={24}
            />
          )}
        </div>
      )}

      {!isImage && (
        <div className="flex h-40 items-center justify-center bg-slate-50">
          <FileText size={42} className="text-slate-400" />
        </div>
      )}

      <div className="flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex min-w-0 items-center gap-2">
          <ImageIcon size={18} className="shrink-0 text-slate-400" />
          <p className="truncate text-sm font-semibold text-slate-700">
            {attachment.originalFilename || "Attachment"}
          </p>
        </div>

        <button
          type="button"
          onClick={handleDownload}
          disabled={isDownloading}
          className="inline-flex shrink-0 items-center justify-center gap-2 rounded-lg border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-700 transition hover:border-blue-300 hover:bg-blue-50 hover:text-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
        >
          {isDownloading ? (
            <RefreshCw size={15} className="animate-spin" />
          ) : (
            <Download size={15} />
          )}
          Download
        </button>
      </div>
    </div>
  );
}

function ReportDetailsPage() {
  const { reportId } = useParams();

  const {
    report,
    attachments,
    isLoading,
    error,
    refreshReport,
  } = useReportDetails(reportId);

  if (isLoading) {
    return (
      <div className="flex min-h-[70vh] items-center justify-center bg-slate-50 px-4">
        <div className="text-center">
          <RefreshCw
            size={32}
            className="mx-auto animate-spin text-blue-700"
          />
          <p className="mt-4 text-sm font-medium text-slate-600">
            Loading report details...
          </p>
          <p className="mt-1 text-xs text-slate-400">
            Please wait while we retrieve your report.
          </p>
        </div>
      </div>
    );
  }

  if (error || !report) {
    return (
      <div className="min-h-[70vh] bg-slate-50 px-4 py-12">
        <div className="mx-auto max-w-lg rounded-2xl border border-red-100 bg-white p-7 text-center shadow-sm">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-red-50 text-red-600">
            <AlertCircle size={28} />
          </div>

          <h1 className="mt-5 text-xl font-bold text-slate-900">
            Unable to Load Report
          </h1>

          <p className="mt-2 text-sm leading-6 text-slate-600">
            {error || "The requested report could not be found."}
          </p>

          <div className="mt-6 flex flex-col justify-center gap-3 sm:flex-row">
            <button
              type="button"
              onClick={refreshReport}
              className="inline-flex items-center justify-center gap-2 rounded-lg bg-blue-700 px-5 py-3 text-sm font-semibold text-white transition hover:bg-blue-800"
            >
              <RefreshCw size={16} />
              Try Again
            </button>

            <Link
              to="/citizen/my-reports"
              className="rounded-lg border border-slate-300 px-5 py-3 text-sm font-semibold text-slate-700 transition hover:bg-slate-50"
            >
              Back to My Reports
            </Link>
          </div>
        </div>
      </div>
    );
  }

  const status = report.civicIssueStatus || report.status;

  return (
    <div className="min-h-screen bg-[#f7f8fa] px-4 py-6 sm:px-6 sm:py-9 lg:px-8">
      <div className="mx-auto max-w-5xl">
        <Link
          to="/citizen/my-reports"
          className="mb-6 inline-flex items-center gap-2 text-sm font-semibold text-slate-600 transition hover:text-blue-700"
        >
          <ArrowLeft size={17} />
          Back to My Reports
        </Link>

        <div className="mb-6">
          <p className="text-xs font-bold uppercase tracking-[0.16em] text-blue-700">
            Citizen Portal / Report Tracking
          </p>
          <h1 className="mt-2 text-2xl font-bold tracking-tight text-slate-950 sm:text-3xl">
            Report Details
          </h1>
          <p className="mt-2 text-sm leading-6 text-slate-500">
            View your submitted report, location and current resolution progress.
          </p>
        </div>

        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          {/* Report Header */}
          <div className="border-b border-slate-200 bg-white p-5 sm:p-7">
            <div className="flex flex-col gap-5 sm:flex-row sm:items-start sm:justify-between">
              <div className="flex min-w-0 items-start gap-4">
                <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-blue-50 text-blue-700">
                  <FileText size={24} />
                </div>

                <div className="min-w-0">
                  <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                    Civic Issue Report
                  </p>

                  <h2 className="mt-1 text-xl font-bold text-slate-950 sm:text-2xl">
                    {report.categoryName || "Civic Report"}
                  </h2>

                  <p className="mt-2 break-all text-xs text-slate-500">
                    Report ID: {report.id}
                  </p>
                </div>
              </div>

              <div className="flex flex-col items-start gap-2 sm:items-end">
                <span className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                  Current Status
                </span>

                <span
                  className={`inline-flex items-center gap-2 rounded-full px-3.5 py-2 text-sm font-bold ring-1 ring-inset ${getStatusStyle(status)}`}
                >
                  <span className="h-2 w-2 rounded-full bg-current" />
                  {formatStatus(status)}
                </span>
              </div>
            </div>
          </div>

          {/* Report Overview */}
          <div className="grid gap-6 border-b border-slate-200 bg-slate-50/70 p-5 sm:grid-cols-2 sm:p-7">
            <DetailItem icon={CalendarDays} label="Submitted On">
              {formatDate(report.createdAt)}
            </DetailItem>

            <DetailItem icon={Clock} label="Last Updated">
              {formatDate(report.updatedAt)}
            </DetailItem>

            <DetailItem icon={Hash} label="Category Code">
              {report.categoryCode}
            </DetailItem>

            <DetailItem icon={CheckCircle2} label="Report Status">
              {formatStatus(report.status)}
            </DetailItem>
          </div>

          {/* Description */}
          <section className="border-b border-slate-200 p-5 sm:p-7">
            <SectionHeading
              icon={ClipboardList}
              title="Report Description"
              description="The details you provided when submitting this civic issue."
            />

            <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 sm:p-5">
              <p className="whitespace-pre-wrap text-sm leading-7 text-slate-700">
                {report.description || "No description provided."}
              </p>
            </div>
          </section>

          {/* Location Information */}
          <section className="border-b border-slate-200 p-5 sm:p-7">
            <SectionHeading
              icon={MapPin}
              title="Location Information"
              description="The reported location of the civic issue."
            />

            <div className="grid gap-5 sm:grid-cols-2">
              <DetailItem icon={MapPin} label="Location Description">
                {report.locationDescription ||
                  "No location description provided"}
              </DetailItem>

              <DetailItem icon={MapPin} label="GPS Coordinates">
                {report.latitude != null && report.longitude != null
                  ? `${report.latitude}, ${report.longitude}`
                  : "Coordinates unavailable"}
              </DetailItem>
            </div>
          </section>

          {/* Interactive Map */}
          <section className="border-b border-slate-200 p-5 sm:p-7">
            <SectionHeading
              icon={MapPin}
              title="Report Location on Map"
              description="Explore the location where you reported the civic issue."
            />

            <div className="overflow-hidden rounded-xl border border-slate-200">
              <ReportLocationMap
                latitude={report.latitude}
                longitude={report.longitude}
                locationDescription={report.locationDescription}
              />
            </div>
          </section>

          {/* Linked Civic Issue */}
          <section className="border-b border-slate-200 p-5 sm:p-7">
            <SectionHeading
              icon={Building2}
              title="Linked Civic Issue"
              description="Information about the official civic issue created from your report."
            />

            {report.civicIssueId ? (
              <div className="rounded-xl border border-blue-200 bg-blue-50/60 p-4 sm:p-5">
                <div className="flex items-start gap-3">
                  <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-white text-blue-700">
                    <Building2 size={20} />
                  </div>

                  <div className="min-w-0">
                    <p className="text-xs font-semibold uppercase tracking-wide text-blue-700">
                      Official Issue Code
                    </p>

                    <p className="mt-1 break-all text-base font-bold text-slate-900">
                      {report.civicIssueCode || report.civicIssueId}
                    </p>

                    <div className="mt-3 flex flex-wrap items-center gap-2 text-sm text-slate-600">
                      <span>Issue Status:</span>
                      <span className="font-bold text-slate-900">
                        {formatStatus(report.civicIssueStatus)}
                      </span>
                    </div>
                  </div>
                </div>
              </div>
            ) : (
              <div className="rounded-xl border border-slate-200 bg-slate-50 p-4">
                <p className="text-sm leading-6 text-slate-600">
                  This report has not yet been linked to an official civic issue.
                  Please check again later for updates.
                </p>
              </div>
            )}
          </section>

          {/* Attachments */}
          <section className="p-5 sm:p-7">
            <SectionHeading
              icon={ImageIcon}
              title="Uploaded Attachments"
              description="Photographs and supporting documents attached to your report."
            />

            {attachments.length > 0 ? (
              <div className="grid gap-4 sm:grid-cols-2">
                {attachments.map((attachment) => (
                  <AttachmentCard
                    key={attachment.id}
                    reportId={report.id}
                    attachment={attachment}
                  />
                ))}
              </div>
            ) : (
              <div className="rounded-xl border border-dashed border-slate-300 bg-slate-50 px-4 py-8 text-center">
                <ImageIcon
                  size={30}
                  className="mx-auto text-slate-400"
                />
                <p className="mt-3 text-sm font-semibold text-slate-700">
                  No attachments available
                </p>
                <p className="mt-1 text-xs text-slate-500">
                  No photographs or documents were uploaded with this report.
                </p>
              </div>
            )}
          </section>
        </div>

        <div className="mt-5 flex flex-col items-start justify-between gap-3 rounded-xl border border-slate-200 bg-white px-5 py-4 sm:flex-row sm:items-center">
          <p className="text-sm text-slate-500">
            Need to review another submission?
          </p>

          <Link
            to="/citizen/my-reports"
            className="inline-flex items-center gap-2 text-sm font-bold text-blue-700 transition hover:text-blue-900"
          >
            View all my reports
            <ArrowLeft size={15} className="rotate-180" />
          </Link>
        </div>
      </div>
    </div>
  );
}

export default ReportDetailsPage;
