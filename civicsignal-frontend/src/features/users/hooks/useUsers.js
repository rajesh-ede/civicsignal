
import { useCallback, useEffect, useState } from "react";
import userService from "../services/userService";

function useUsers() {
  const [users, setUsers] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  const [role, setRole] = useState("");
  const [status, setStatus] = useState("");

  const [currentPage, setCurrentPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const fetchUsers = useCallback(
    async (page = 0, selectedRole = role, selectedStatus = status) => {
      try {
        setIsLoading(true);
        setError("");

        const params = {
          page,
          size: 10,
          sort: "createdAt,desc",
        };

        if (selectedRole) params.role = selectedRole;
        if (selectedStatus) params.status = selectedStatus;

        const data = await userService.getUsers(params);

        setUsers(data.content || []);
        setCurrentPage(data.number ?? page);
        setTotalPages(data.totalPages ?? 0);
        setTotalElements(data.totalElements ?? 0);
      } catch (err) {
        setError(
          err.response?.data?.message ||
            "Unable to load users. Please try again."
        );
      } finally {
        setIsLoading(false);
      }
    },
    [role, status]
  );

  useEffect(() => {
    fetchUsers(0);
  }, [fetchUsers]);

  const filterByRole = (value) => {
    setRole(value);
    setCurrentPage(0);
    fetchUsers(0, value, status);
  };

  const filterByStatus = (value) => {
    setStatus(value);
    setCurrentPage(0);
    fetchUsers(0, role, value);
  };

  const goToPage = (page) => {
    if (page >= 0 && page < totalPages) {
      fetchUsers(page);
    }
  };

  const refreshUsers = () => fetchUsers(currentPage);

  return {
    users,
    isLoading,
    error,
    role,
    status,
    currentPage,
    totalPages,
    totalElements,
    filterByRole,
    filterByStatus,
    goToPage,
    refreshUsers,
  };
}

export default useUsers;
