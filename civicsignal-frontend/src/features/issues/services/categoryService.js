
import apiClient from "../../../services/apiClient";

const categoryService = {
  async getAllCategories() {
    const response = await apiClient.get("/categories");
    return response.data;
  },
};

export default categoryService;
