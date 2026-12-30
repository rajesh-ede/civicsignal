
import {
  createContext,
  useEffect,
  useState,
} from "react";

import authService from "../features/auth/services/authService";

export const AuthContext = createContext(null);

function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [isLoading, setIsLoading] = useState(true);

  // Restore an existing login when the application starts.
  useEffect(() => {
    const restoreSession = async () => {
      const token = localStorage.getItem("civicsignal_token");

      if (!token) {
        setIsLoading(false);
        return;
      }

      try {
        const currentUser = await authService.getCurrentUser();
        setUser(currentUser);
      } catch (error) {
        localStorage.removeItem("civicsignal_token");
        setUser(null);
      } finally {
        setIsLoading(false);
      }
    };

    restoreSession();
  }, []);

  // Shared login logic.
  const login = async (credentials) => {
    const response = await authService.login(credentials);

    localStorage.setItem("civicsignal_token", response.accessToken);

    setUser({
      id: response.userId,
      fullName: response.fullName,
      email: response.email,
      role: response.role,
    });

    return response;
  };

  // Shared registration logic.
  const register = async (userData) => {
    const response = await authService.register(userData);

    localStorage.setItem("civicsignal_token", response.accessToken);

    setUser({
      id: response.userId,
      fullName: response.fullName,
      email: response.email,
      role: response.role,
    });

    return response;
  };

  // Logout logic.
  const logout = () => {
    localStorage.removeItem("civicsignal_token");
    setUser(null);
  };

  const value = {
    user,
    isLoading,
    isAuthenticated: Boolean(user),
    login,
    register,
    logout,
  };

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
}

export default AuthProvider;
