
import apiClient from "../../../services/apiClient";

const userService = {
  // Get users with optional role, status and pagination filters.
  async getUsers(params = {}) {
    const response = await apiClient.get("/users", { params });
    return response.data;
  },

  // Get individual user details.
  async getUserById(userId) {
    const response = await apiClient.get(`/users/${userId}`);
    return response.data;
  },

  // Change user role.
  async changeUserRole(userId, role) {
    const response = await apiClient.patch(
      `/users/${userId}/role`,
      { role }
    );
    return response.data;
  },

  // Change account status.
  async changeUserStatus(userId, status) {
    const response = await apiClient.patch(
      `/users/${userId}/status`,
      { status }
    );
    return response.data;
  },
};

export default userService;
