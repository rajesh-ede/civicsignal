
import { useCallback, useEffect, useState } from "react";
import officerService from "../services/officerService";

function useOfficerIssues() {
  const [issues, setIssues] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  const [status, setStatus] = useState("");
  const [priority, setPriority] = useState("");

  const [currentPage, setCurrentPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const fetchIssues = useCallback(async () => {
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

      if (priority) {
        params.priority = priority;
      }

      const data = await officerService.getIssues(params);

      setIssues(data.content || []);
      setCurrentPage(data.number ?? currentPage);
      setTotalPages(data.totalPages ?? 0);
      setTotalElements(data.totalElements ?? 0);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load civic issues. Please try again."
      );
    } finally {
      setIsLoading(false);
    }
  }, [currentPage, status, priority]);

  useEffect(() => {
    fetchIssues();
  }, [fetchIssues]);

  const filterByStatus = (value) => {
    setStatus(value);
    setCurrentPage(0);
  };

  const filterByPriority = (value) => {
    setPriority(value);
    setCurrentPage(0);
  };

  const goToPage = (page) => {
    if (page >= 0 && page < totalPages) {
      setCurrentPage(page);
    }
  };

  const refreshIssues = () => {
    fetchIssues();
  };

  return {
    issues,
    isLoading,
    error,
    status,
    priority,
    currentPage,
    totalPages,
    totalElements,
    filterByStatus,
    filterByPriority,
    goToPage,
    refreshIssues,
  };
}

export default useOfficerIssues;
