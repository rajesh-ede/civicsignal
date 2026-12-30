
import apiClient from "../../../services/apiClient";

const notificationService = {
  async getNotifications(params = {}) {
    const response = await apiClient.get("/notifications", {
      params: {
        page: 0,
        size: 10,
        sort: "createdAt,desc",
        ...params,
      },
    });

    return response.data;
  },

  async getUnreadCount() {
    const response = await apiClient.get("/notifications/unread/count");
    return response.data;
  },

  async markAsRead(notificationId) {
    const response = await apiClient.patch(
      `/notifications/${notificationId}/read`
    );

    return response.data;
  },

  async markAllAsRead() {
    const response = await apiClient.patch("/notifications/read-all");
    return response.data;
  },
};

export default notificationService;
