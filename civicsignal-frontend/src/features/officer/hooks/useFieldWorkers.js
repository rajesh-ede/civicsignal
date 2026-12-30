
import { useCallback, useEffect, useMemo, useState } from "react";
import officerService from "../services/officerService";

function useFieldWorkers() {
  const [memberships, setMemberships] = useState([]);
  const [workers, setWorkers] = useState([]);
  const [selectedDepartmentId, setSelectedDepartmentId] = useState("");
  const [searchTerm, setSearchTerm] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  const loadFieldWorkers = useCallback(async () => {
    try {
      setIsLoading(true);
      setError("");

      const activeMemberships = await officerService.getMyMemberships();

      const officerMemberships = activeMemberships.filter(
        (membership) =>
          membership.active !== false &&
          membership.userRole === "DEPARTMENT_OFFICER"
      );

      setMemberships(officerMemberships);

      if (officerMemberships.length === 0) {
        setWorkers([]);
        setSelectedDepartmentId("");
        return;
      }

      const currentDepartmentExists = officerMemberships.some(
        (membership) => membership.departmentId === selectedDepartmentId
      );

      const departmentId = currentDepartmentExists
        ? selectedDepartmentId
        : (
            officerMemberships.find((membership) => membership.primary) ||
            officerMemberships[0]
          ).departmentId;

      setSelectedDepartmentId(departmentId);

      const fieldWorkers = await officerService.getFieldWorkers(departmentId);
      setWorkers(fieldWorkers);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load field workers. Please try again."
      );
      setWorkers([]);
    } finally {
      setIsLoading(false);
    }
  }, [selectedDepartmentId]);

  useEffect(() => {
    loadFieldWorkers();
  }, [loadFieldWorkers]);

  const departments = useMemo(
    () =>
      memberships.map((membership) => ({
        id: membership.departmentId,
        name: membership.departmentName,
        code: membership.departmentCode,
        primary: membership.primary,
      })),
    [memberships]
  );

  const filteredWorkers = useMemo(() => {
    const query = searchTerm.trim().toLowerCase();

    if (!query) return workers;

    return workers.filter(
      (worker) =>
        worker.userFullName?.toLowerCase().includes(query) ||
        worker.userEmail?.toLowerCase().includes(query)
    );
  }, [workers, searchTerm]);

  const selectDepartment = (departmentId) => {
    setSelectedDepartmentId(departmentId);
  };

  return {
    memberships,
    departments,
    workers,
    filteredWorkers,
    selectedDepartmentId,
    searchTerm,
    isLoading,
    error,
    setSearchTerm,
    selectDepartment,
    refreshWorkers: loadFieldWorkers,
  };
}

export default useFieldWorkers;
