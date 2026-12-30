import { useCallback, useEffect, useState } from "react";
import reportService from "../services/reportService";

function useReportDetails(reportId) {
  const [report, setReport] = useState(null);
  const [attachments, setAttachments] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchReportDetails = useCallback(async () => {
    if (!reportId) {
      setError("Invalid report ID.");
      setIsLoading(false);
      return;
    }

    try {
      setIsLoading(true);
      setError("");

      const reportData = await reportService.getReportById(reportId);
      setReport(reportData);

      try {
        const attachmentData =
          await reportService.getAttachments(reportId);

        setAttachments(
          Array.isArray(attachmentData) ? attachmentData : []
        );
      } catch {
        // Keep report details available even if attachments fail to load.
        setAttachments([]);
      }
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load report details. Please try again."
      );
    } finally {
      setIsLoading(false);
    }
  }, [reportId]);

  useEffect(() => {
    fetchReportDetails();
  }, [fetchReportDetails]);

  return {
    report,
    attachments,
    isLoading,
    error,
    refreshReport: fetchReportDetails,
  };
}

export default useReportDetails;