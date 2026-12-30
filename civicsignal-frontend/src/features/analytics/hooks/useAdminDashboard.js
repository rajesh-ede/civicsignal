
import { useCallback, useEffect, useState } from "react";
import analyticsService from "../services/analyticsService";

function useAdminDashboard() {
  const [dashboard, setDashboard] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchDashboard = useCallback(async () => {
    try {
      setIsLoading(true);
      setError("");

      const data = await analyticsService.getDashboard();

      setDashboard(data);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load analytics dashboard. Please try again."
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchDashboard();
  }, [fetchDashboard]);

  return {
    dashboard,
    isLoading,
    error,
    refreshDashboard: fetchDashboard,
  };
}

export default useAdminDashboard;
