
import { useCallback, useEffect, useState } from "react";
import officerService from "../services/officerService";

function useOfficerIssueDetails(issueId) {
  const [issue, setIssue] = useState(null);
  const [assignments, setAssignments] = useState([]);
  const [resolutions, setResolutions] = useState([]);

  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchIssueDetails = useCallback(async () => {
    if (!issueId) {
      setError("Invalid civic issue ID.");
      setIsLoading(false);
      return;
    }

    try {
      setIsLoading(true);
      setError("");

      const issueData = await officerService.getIssueById(issueId);
      setIssue(issueData);

      const [assignmentResult, resolutionResult] =
        await Promise.allSettled([
          officerService.getIssueAssignments(issueId, {
            page: 0,
            size: 20,
            sort: "createdAt,desc",
          }),
          officerService.getIssueResolutions(issueId, {
            page: 0,
            size: 20,
            sort: "createdAt,desc",
          }),
        ]);

      if (assignmentResult.status === "fulfilled") {
        const data = assignmentResult.value;
        setAssignments(
          Array.isArray(data) ? data : data.content || []
        );
      } else {
        setAssignments([]);
      }

      if (resolutionResult.status === "fulfilled") {
        const data = resolutionResult.value;
        setResolutions(
          Array.isArray(data) ? data : data.content || []
        );
      } else {
        setResolutions([]);
      }
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load civic issue details. Please try again."
      );
    } finally {
      setIsLoading(false);
    }
  }, [issueId]);

  useEffect(() => {
    fetchIssueDetails();
  }, [fetchIssueDetails]);

  return {
    issue,
    assignments,
    resolutions,
    isLoading,
    error,
    refreshIssueDetails: fetchIssueDetails,
  };
}

export default useOfficerIssueDetails;
