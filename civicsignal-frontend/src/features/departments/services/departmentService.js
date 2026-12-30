
import apiClient from "../../../services/apiClient";

// Fetch all departments.
export const getDepartments = async (page = 0, size = 20) => {
  const response = await apiClient.get("/departments", {
    params: { page, size },
  });

  return response.data;
};

// Fetch only active departments.
export const getActiveDepartments = async (page = 0, size = 20) => {
  const response = await apiClient.get("/departments/active", {
    params: { page, size },
  });

  return response.data;
};

// Fetch department memberships.
export const getDepartmentMemberships = async (
  departmentId,
  activeOnly = true,
  page = 0,
  size = 20
) => {
  const response = await apiClient.get(
    `/departments/${departmentId}/memberships`,
    {
      params: { activeOnly, page, size },
    }
  );

  return response.data;
};

// Assign staff member to department.
export const assignDepartmentMembership = async (
  departmentId,
  membershipData
) => {
  const response = await apiClient.post(
    `/departments/${departmentId}/memberships`,
    membershipData
  );

  return response.data;
};

// End department membership.
export const endDepartmentMembership = async (
  departmentId,
  membershipId
) => {
  const response = await apiClient.patch(
    `/departments/${departmentId}/memberships/${membershipId}/end`
  );

  return response.data;
};

// Set primary department.
export const setPrimaryDepartmentMembership = async (
  departmentId,
  membershipId
) => {
  const response = await apiClient.patch(
    `/departments/${departmentId}/memberships/${membershipId}/primary`
  );

  return response.data;
};
