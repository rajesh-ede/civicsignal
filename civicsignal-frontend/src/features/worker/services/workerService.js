import apiClient from "../../../services/apiClient";

const workerService = {
  // Get assignments belonging to the logged-in field worker.
  async getMyAssignments(params = {}) {
    const response = await apiClient.get("/assignments/my", {
      params,
    });

    return response.data;
  },

  // Get details of a particular assignment.
  async getAssignmentById(assignmentId) {
    const response = await apiClient.get(
      `/assignments/${assignmentId}`
    );

    return response.data;
  },
  async getMyWorkHistory(params = {}) {
  const response = await apiClient.get("/assignments/my/history", {
    params,
  });

  return response.data;
},
  
  // Accept an assigned civic issue or update assignment status.
  async updateAssignmentStatus(assignmentId, status, reason = "") {
    const response = await apiClient.patch(
      `/assignments/${assignmentId}/status`,
      {
        status,
        reason,
      }
    );

    return response.data;
  },

  // Submit completed work for officer review.
  async submitResolution(assignmentId, workDescription) {
    const response = await apiClient.post(
      `/assignments/${assignmentId}/resolutions`,
      {
        workDescription,
      }
    );

    return response.data;
  },
};

export default workerService;