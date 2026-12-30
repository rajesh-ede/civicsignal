
import { useEffect, useState } from "react";
import { UserPlus, LoaderCircle, CheckCircle2, AlertCircle } from "lucide-react";
import officerService from "../services/officerService";

function AssignWorkerPanel({ issue, onAssigned }) {
  const [workers, setWorkers] = useState([]);
  const [selectedWorkerId, setSelectedWorkerId] = useState("");
  const [notes, setNotes] = useState("");

  const [isLoading, setIsLoading] = useState(true);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  useEffect(() => {
    let isActive = true;

    async function loadWorkers() {
      try {
        setIsLoading(true);
        setError("");

        const data = await officerService.getFieldWorkers(
          issue.departmentId
        );

        if (isActive) {
          setWorkers(data);
        }
      } catch (err) {
        if (isActive) {
          setError(
            err.response?.data?.message ||
              "Unable to load field workers."
          );
        }
      } finally {
        if (isActive) setIsLoading(false);
      }
    }

    if (issue?.departmentId) {
      loadWorkers();
    } else {
      setIsLoading(false);
      setError("Department information is unavailable.");
    }

    return () => {
      isActive = false;
    };
  }, [issue?.departmentId]);

  async function handleAssign(event) {
    event.preventDefault();

    if (!selectedWorkerId) {
      setError("Please select a field worker.");
      return;
    }

    try {
      setIsSubmitting(true);
      setError("");
      setSuccess("");

      await officerService.createAssignment(
        issue.id,
        selectedWorkerId,
        notes.trim()
      );

      setSuccess("Field worker assigned successfully!");
      setSelectedWorkerId("");
      setNotes("");

      await onAssigned?.();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to assign field worker. Please try again."
      );
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
      <div className="mb-5 flex items-center gap-3">
        <div className="rounded-xl bg-blue-50 p-2.5">
          <UserPlus size={20} className="text-blue-700" />
        </div>

        <div>
          <h2 className="text-lg font-bold text-slate-900">
            Assign Field Worker
          </h2>
          <p className="text-sm text-slate-500">
            Assign this issue to an active worker in {issue.departmentName}.
          </p>
        </div>
      </div>

      {error && (
        <div className="mb-4 flex gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
          <AlertCircle size={18} className="shrink-0" />
          {error}
        </div>
      )}

      {success && (
        <div className="mb-4 flex gap-2 rounded-lg border border-green-200 bg-green-50 p-3 text-sm text-green-700">
          <CheckCircle2 size={18} className="shrink-0" />
          {success}
        </div>
      )}

      <form onSubmit={handleAssign} className="space-y-4">
        <div>
          <label
            htmlFor="fieldWorker"
            className="mb-2 block text-sm font-semibold text-slate-700"
          >
            Select Field Worker
          </label>

          <select
            id="fieldWorker"
            value={selectedWorkerId}
            onChange={(event) => setSelectedWorkerId(event.target.value)}
            disabled={isLoading || isSubmitting}
            className="w-full rounded-xl border border-slate-300 bg-white px-4 py-3 text-sm outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100 disabled:bg-slate-100"
            required
          >
            <option value="">
              {isLoading ? "Loading field workers..." : "Choose a field worker"}
            </option>

            {workers.map((worker) => (
              <option key={worker.userId} value={worker.userId}>
                {worker.userFullName} ({worker.userEmail})
              </option>
            ))}
          </select>

          {!isLoading && workers.length === 0 && !error && (
            <p className="mt-2 text-sm text-amber-700">
              No active field workers are available in this department.
            </p>
          )}
        </div>

        <div>
          <label
            htmlFor="assignmentNotes"
            className="mb-2 block text-sm font-semibold text-slate-700"
          >
            Assignment Instructions
          </label>

          <textarea
            id="assignmentNotes"
            rows={3}
            maxLength={2000}
            value={notes}
            onChange={(event) => setNotes(event.target.value)}
            placeholder="Enter instructions for the field worker..."
            disabled={isSubmitting}
            className="w-full rounded-xl border border-slate-300 px-4 py-3 text-sm outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
          />
        </div>

        <button
          type="submit"
          disabled={
            isLoading ||
            isSubmitting ||
            workers.length === 0 ||
            !selectedWorkerId
          }
          className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-blue-600 px-5 py-3 text-sm font-bold text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50 sm:w-auto"
        >
          {isSubmitting ? (
            <>
              <LoaderCircle size={17} className="animate-spin" />
              Assigning...
            </>
          ) : (
            <>
              <UserPlus size={17} />
              Assign Worker
            </>
          )}
        </button>
      </form>
    </section>
  );
}

export default AssignWorkerPanel;
