
import { useCallback, useEffect, useState } from "react";
import reportService from "../services/reportService";

function useMyReports() {
  const [reports, setReports] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");
  const [currentPage, setCurrentPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const fetchReports = useCallback(async (page = 0) => {
    try {
      setIsLoading(true);
      setError("");

      const data = await reportService.getMyReports({
        page,
        size: 10,
        sort: "createdAt,desc",
      });

      setReports(data.content || []);
      setCurrentPage(data.number ?? page);
      setTotalPages(data.totalPages ?? 0);
      setTotalElements(data.totalElements ?? 0);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to load your reports. Please try again."
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchReports(0);
  }, [fetchReports]);

  const goToPage = (page) => {
    if (page >= 0 && page < totalPages) {
      fetchReports(page);
    }
  };

  return {
    reports,
    isLoading,
    error,
    currentPage,
    totalPages,
    totalElements,
    goToPage,
    refreshReports: () => fetchReports(currentPage),
  };
}

export default useMyReports;
