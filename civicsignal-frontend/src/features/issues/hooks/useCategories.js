
import { useEffect, useState } from "react";
import categoryService from "../services/categoryService";

function useCategories() {
  const [categories, setCategories] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    const fetchCategories = async () => {
      try {
        setIsLoading(true);
        setError("");

        const data = await categoryService.getAllCategories();

        setCategories(data);
      } catch (err) {
        setError(
          err.response?.data?.message ||
          "Unable to load issue categories. Please try again."
        );
      } finally {
        setIsLoading(false);
      }
    };

    fetchCategories();
  }, []);

  return {
    categories,
    isLoading,
    error,
  };
}

export default useCategories;
