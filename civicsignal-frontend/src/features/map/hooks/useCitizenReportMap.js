import { useCallback, useEffect, useState } from "react";
import reportService from "../../issues/services/reportService";

function useCitizenReportMap() {
  const [reports, setReports] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchReports = useCallback(async () => {
    try {
      setIsLoading(true);
      setError("");

      // Fetch the citizen's report summaries.
      const response = await reportService.getMyReports({
        page: 0,
        size: 100,
        sort: "createdAt,desc",
      });

      const reportSummaries = response.content || [];

      // Fetch full report details to obtain coordinates.
      const results = await Promise.allSettled(
        reportSummaries.map((report) =>
          reportService.getReportById(report.id)
        )
      );

      const reportsWithLocations = results
        .filter((result) => result.status === "fulfilled")
        .map((result) => result.value)
        .filter((report) => {
          const latitude = Number(report.latitude);
          const longitude = Number(report.longitude);

          return (
            report.latitude !== null &&
            report.latitude !== undefined &&
            report.longitude !== null &&
            report.longitude !== undefined &&
            Number.isFinite(latitude) &&
            Number.isFinite(longitude) &&
            latitude >= -90 &&
            latitude <= 90 &&
            longitude >= -180 &&
            longitude <= 180
          );
        });

      setReports(reportsWithLocations);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load report locations. Please try again."
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchReports();
  }, [fetchReports]);

  return {
    reports,
    isLoading,
    error,
    refreshReports: fetchReports,
  };
}

export default useCitizenReportMap;