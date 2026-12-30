
import apiClient from "../../../services/apiClient";

const analyticsService = {
  async getDashboard() {
    const response = await apiClient.get("/analytics/dashboard");
    return response.data;
  },
};

export default analyticsService;
