
import { useCallback, useEffect, useState } from "react";
import reportService from "../../issues/services/reportService";

function useCitizenDashboardStats() {
  const [stats, setStats] = useState({
    total: 0,
    resolved: 0,
    inProgress: 0,
    pending: 0,
  });

  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchStats = useCallback(async () => {
    try {
      setIsLoading(true);
      setError("");

      const firstPage = await reportService.getMyReports({
        page: 0,
        size: 100,
        sort: "createdAt,desc",
      });

      let allReports = firstPage.content || [];

      // Fetch additional pages if the citizen has more than 100 reports.
      for (let page = 1; page < (firstPage.totalPages || 0); page++) {
        const response = await reportService.getMyReports({
          page,
          size: 100,
          sort: "createdAt,desc",
        });

        allReports = [...allReports, ...(response.content || [])];
      }

      const newStats = {
        total: firstPage.totalElements ?? allReports.length,
        resolved: 0,
        inProgress: 0,
        pending: 0,
      };

      allReports.forEach((report) => {
        const status = (
          report.civicIssueStatus || report.status || ""
        ).toUpperCase();

        if (status === "RESOLVED" || status === "COMPLETED") {
          newStats.resolved++;
        } else if (
          ["IN_PROGRESS", "ASSIGNED", "ACCEPTED"].includes(status)
        ) {
          newStats.inProgress++;
        } else if (
          ["SUBMITTED", "UNDER_REVIEW"].includes(status)
        ) {
          newStats.pending++;
        }
      });

      setStats(newStats);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load dashboard statistics."
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchStats();
  }, [fetchStats]);

  return {
    stats,
    isLoading,
    error,
    refreshStats: fetchStats,
  };
}

export default useCitizenDashboardStats;
