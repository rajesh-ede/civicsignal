
import apiClient from "../../../services/apiClient";

const officerService = {
  async getMyMemberships() {
    const response = await apiClient.get("/departments/me/memberships");
    return response.data;
  },

  async getIssues(params = {}) {
    const response = await apiClient.get("/issues", { params });
    return response.data;
  },

  async getIssueById(issueId) {
    const response = await apiClient.get(`/issues/${issueId}`);
    return response.data;
  },

  async getIncomingReports(params = {}) {
    const response = await apiClient.get("/reports/incoming", { params });
    return response.data;
  },

  async convertReportToIssue(reportId) {
    const response = await apiClient.post(`/reports/${reportId}/convert`);
    return response.data;
  },

  async getFieldWorkers(departmentId, params = {}) {
    const response = await apiClient.get(
      `/departments/${departmentId}/memberships`,
      {
        params: {
          activeOnly: true,
          page: 0,
          size: 100,
          ...params,
        },
      }
    );

    const memberships = Array.isArray(response.data)
      ? response.data
      : response.data.content || [];

    return memberships.filter(
      (membership) =>
        membership.active !== false &&
        membership.userRole === "FIELD_WORKER"
    );
  },

  async createAssignment(issueId, fieldWorkerId, notes = "") {
    const response = await apiClient.post(
      `/issues/${issueId}/assignments`,
      { fieldWorkerId, notes }
    );
    return response.data;
  },

  async getIssueAssignments(issueId, params = {}) {
    const response = await apiClient.get(
      `/issues/${issueId}/assignments`,
      { params }
    );
    return response.data;
  },

  async getIssueResolutions(issueId, params = {}) {
    const response = await apiClient.get(
      `/issues/${issueId}/resolutions`,
      { params }
    );
    return response.data;
  },

  async approveResolution(resolutionId, remarks = "") {
    const response = await apiClient.patch(
      `/resolutions/${resolutionId}/approve`,
      { remarks }
    );
    return response.data;
  },

  async rejectResolution(resolutionId, remarks) {
    const response = await apiClient.patch(
      `/resolutions/${resolutionId}/reject`,
      { remarks }
    );
    return response.data;
  },
};

export default officerService;
