
import { useCallback, useEffect, useState } from "react";
import workerService from "../services/workerService";

function useWorkerWorkHistory() {
  const [assignments, setAssignments] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  const [status, setStatus] = useState("");
  const [currentPage, setCurrentPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const fetchWorkHistory = useCallback(async () => {
    try {
      setIsLoading(true);
      setError("");

      const params = {
        page: currentPage,
        size: 10,
        sort: "createdAt,desc",
      };

      if (status) {
        params.status = status;
      }

      const data = await workerService.getMyAssignments(params);

      const historyStatuses = ["COMPLETED", "CANCELLED"];

      // Keep only historical assignments.
      const history = (data.content || []).filter((assignment) =>
        historyStatuses.includes(assignment.status)
      );

      setAssignments(history);
      setTotalPages(data.totalPages ?? 0);
      setTotalElements(data.totalElements ?? 0);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load your work history. Please try again."
      );
    } finally {
      setIsLoading(false);
    }
  }, [currentPage, status]);

  useEffect(() => {
    fetchWorkHistory();
  }, [fetchWorkHistory]);

  const filterByStatus = (value) => {
    setStatus(value);
    setCurrentPage(0);
  };

  const goToPage = (page) => {
    if (page >= 0 && page < totalPages) {
      setCurrentPage(page);
    }
  };

  return {
    assignments,
    isLoading,
    error,
    status,
    currentPage,
    totalPages,
    totalElements,
    filterByStatus,
    goToPage,
    refreshWorkHistory: fetchWorkHistory,
  };
}

export default useWorkerWorkHistory;
