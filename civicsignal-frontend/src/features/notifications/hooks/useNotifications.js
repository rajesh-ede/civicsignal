
import { useCallback, useEffect, useState } from "react";
import notificationService from "../services/notificationService";

function useNotifications() {
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState("");

  const refreshUnreadCount = useCallback(async () => {
    try {
      const data = await notificationService.getUnreadCount();
      setUnreadCount(data.unreadCount ?? 0);
    } catch (err) {
      console.error("Unable to load unread notification count:", err);
    }
  }, []);

  const fetchNotifications = useCallback(async () => {
    try {
      setIsLoading(true);
      setError("");

      const [notificationData, countData] = await Promise.all([
        notificationService.getNotifications(),
        notificationService.getUnreadCount(),
      ]);

      setNotifications(notificationData.content || []);
      setUnreadCount(countData.unreadCount ?? 0);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load notifications."
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  const markAsRead = async (notificationId) => {
    try {
      const updated = await notificationService.markAsRead(notificationId);

      setNotifications((previous) =>
        previous.map((item) =>
          item.id === notificationId ? updated : item
        )
      );

      await refreshUnreadCount();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to mark notification as read."
      );
    }
  };

  const markAllAsRead = async () => {
    try {
      await notificationService.markAllAsRead();

      setNotifications((previous) =>
        previous.map((item) => ({
          ...item,
          read: true,
        }))
      );

      setUnreadCount(0);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to mark notifications as read."
      );
    }
  };

  useEffect(() => {
    refreshUnreadCount();
  }, [refreshUnreadCount]);

  return {
    notifications,
    unreadCount,
    isLoading,
    error,
    fetchNotifications,
    markAsRead,
    markAllAsRead,
    refreshUnreadCount,
  };
}

export default useNotifications;
