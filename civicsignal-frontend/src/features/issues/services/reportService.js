
import apiClient from "../../../services/apiClient";

const reportService = {
  // Submit a new civic issue report.
  async createReport(reportData) {
    const response = await apiClient.post("/reports", reportData);
    return response.data;
  },

  // Upload a photograph to an existing report.
 async uploadAttachment(reportId, file) {
  const formData = new FormData();
  formData.append("file", file);

  const response = await apiClient.post(
    `/reports/${reportId}/attachments`,
    formData,
    {
      headers: {
        "Content-Type": undefined,
      },
    }
  );

  return response.data;
},

  // Fetch reports submitted by the logged-in citizen.
  async getMyReports(params = {}) {
    const response = await apiClient.get("/reports/mine", {
      params,
    });

    return response.data;
  },

  // Fetch a specific report by its ID.
  async getReportById(reportId) {
    const response = await apiClient.get(`/reports/${reportId}`);
    return response.data;
  },

  // Fetch attachments associated with a report.
  async getAttachments(reportId) {
    const response = await apiClient.get(
      `/reports/${reportId}/attachments`
    );

    return response.data;
  },

  // Download an attachment as a Blob.
  async downloadAttachment(reportId, attachmentId) {
    const response = await apiClient.get(
      `/reports/${reportId}/attachments/${attachmentId}`,
      {
        responseType: "blob",
      }
    );

    return response.data;
  },
};

export default reportService;
