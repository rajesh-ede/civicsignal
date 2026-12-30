
import apiClient from "../../../services/apiClient";

const authService = {
  async register(userData) {
    const response = await apiClient.post("/auth/register", userData);
    return response.data;
  },

  async login(credentials) {
    const response = await apiClient.post("/auth/login", credentials);
    return response.data;
  },

  async getCurrentUser() {
    const response = await apiClient.get("/users/me");
    return response.data;
  },
};

export default authService;
