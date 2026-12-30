
import { useState } from "react";
import {
  CheckCircle2,
  XCircle,
  LoaderCircle,
  AlertCircle,
  Clock,
} from "lucide-react";
import officerService from "../services/officerService";

function ResolutionReviewPanel({ resolution, onReviewed }) {
  const [remarks, setRemarks] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const isSubmitted = resolution.status === "SUBMITTED";

  const handleReview = async (action) => {
    setError("");
    setSuccess("");

    if (action === "REJECT" && !remarks.trim()) {
      setError("Please provide a reason before rejecting the resolution.");
      return;
    }

    const confirmed = window.confirm(
      action === "APPROVE"
        ? "Are you sure you want to approve this resolution?"
        : "Are you sure you want to reject this resolution?"
    );

    if (!confirmed) return;

    try {
      setIsSubmitting(true);

      if (action === "APPROVE") {
        await officerService.approveResolution(
          resolution.id,
          remarks.trim()
        );
        setSuccess("Resolution approved successfully. The civic issue should now be resolved.");
      } else {
        await officerService.rejectResolution(
          resolution.id,
          remarks.trim()
        );
        setSuccess("Resolution rejected successfully.");
      }

      setRemarks("");

      if (onReviewed) {
        await onReviewed();
      }
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to review this resolution. Please try again."
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="mt-4 border-t border-slate-100 pt-4">
      {resolution.reviewRemarks && (
        <div className="mb-3 rounded-lg bg-slate-50 p-3">
          <p className="text-xs font-bold uppercase tracking-wide text-slate-500">
            Officer Review Remarks
          </p>
          <p className="mt-1 text-sm text-slate-700">
            {resolution.reviewRemarks}
          </p>
        </div>
      )}

      {resolution.status === "APPROVED" && (
        <div className="rounded-lg bg-emerald-50 p-3 text-sm text-emerald-700">
          <CheckCircle2 size={17} className="mr-2 inline" />
          Resolution approved.
          {resolution.reviewedByName
            ? ` Reviewed by ${resolution.reviewedByName}.`
            : ""}
        </div>
      )}

      {resolution.status === "REJECTED" && (
        <div className="rounded-lg bg-red-50 p-3 text-sm text-red-700">
          <XCircle size={17} className="mr-2 inline" />
          This resolution has been rejected.
        </div>
      )}

      {isSubmitted && (
        <div className="space-y-3">
          <label className="block text-sm font-semibold text-slate-700">
            Review remarks
            <span className="ml-1 font-normal text-slate-400">
              (optional for approval, required for rejection)
            </span>
          </label>

          <textarea
            value={remarks}
            onChange={(event) => setRemarks(event.target.value)}
            maxLength={2000}
            rows={3}
            placeholder="Enter your review remarks..."
            disabled={isSubmitting}
            className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100 disabled:bg-slate-50"
          />

          <p className="text-right text-xs text-slate-400">
            {remarks.length}/2000 characters
          </p>

          {error && (
            <div className="flex items-start gap-2 rounded-lg bg-red-50 p-3 text-sm text-red-700">
              <AlertCircle size={18} className="mt-0.5 shrink-0" />
              {error}
            </div>
          )}

          <div className="flex flex-col gap-2 sm:flex-row">
            <button
              type="button"
              onClick={() => handleReview("APPROVE")}
              disabled={isSubmitting}
              className="inline-flex items-center justify-center gap-2 rounded-lg bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {isSubmitting ? (
                <LoaderCircle size={17} className="animate-spin" />
              ) : (
                <CheckCircle2 size={17} />
              )}
              Approve Resolution
            </button>

            <button
              type="button"
              onClick={() => handleReview("REJECT")}
              disabled={isSubmitting}
              className="inline-flex items-center justify-center gap-2 rounded-lg bg-red-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {isSubmitting ? (
                <LoaderCircle size={17} className="animate-spin" />
              ) : (
                <XCircle size={17} />
              )}
              Reject Resolution
            </button>
          </div>
        </div>
      )}

      {success && (
        <div className="mt-3 rounded-lg bg-emerald-50 p-3 text-sm text-emerald-700">
          {success}
        </div>
      )}

      {!isSubmitted &&
        resolution.reviewedAt && (
          <p className="mt-3 flex items-center gap-2 text-xs text-slate-500">
            <Clock size={14} />
            Reviewed: {new Date(resolution.reviewedAt).toLocaleString()}
          </p>
        )}
    </div>
  );
}

export default ResolutionReviewPanel;
