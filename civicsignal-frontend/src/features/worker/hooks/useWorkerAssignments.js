
import { useCallback, useEffect, useState } from "react";
import workerService from "../services/workerService";

function useWorkerAssignments() {
  const [assignments, setAssignments] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchAssignments = useCallback(async () => {
    try {
      setIsLoading(true);
      setError("");

      const data = await workerService.getMyAssignments();

      setAssignments(
        Array.isArray(data) ? data : data.content || []
      );
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load your assignments. Please try again."
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchAssignments();
  }, [fetchAssignments]);

  return {
    assignments,
    isLoading,
    error,
    refreshAssignments: fetchAssignments,
  };
}

export default useWorkerAssignments;
