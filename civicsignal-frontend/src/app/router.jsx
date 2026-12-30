
import { createBrowserRouter } from "react-router-dom";

import PublicLayout from "../components/layout/PublicLayout";
import ProtectedRoute from "../components/common/ProtectedRoute";

import HomePage from "../features/home/pages/HomePage";
import CitizenDashboard from "../features/home/pages/CitizenDashboard";

import LoginPage from "../features/auth/pages/LoginPage";
import RegistrationPage from "../features/auth/pages/RegistrationPage";

import ReportIssuePage from "../features/issues/pages/ReportIssuePage";
import MyReportsPage from "../features/issues/pages/MyReportsPage";
import ReportDetailsPage from "../features/issues/pages/ReportDetailsPage";

import CitizenMapPage from "../features/map/pages/CitizenMapPage";

import AdminDashboard from "../features/analytics/pages/AdminDashboard";
import UserManagementPage from "../features/users/pages/UserManagementPage";
import DepartmentMembershipPage from "../features/departments/pages/DepartmentMembershipPage";

import OfficerDashboard from "../features/officer/pages/OfficerDashboard";
import OfficerIssueDetailsPage from "../features/officer/pages/OfficerIssueDetailsPage";
import FieldWorkerDirectoryPage from "../features/officer/pages/FieldWorkerDirectoryPage";

import WorkerDashboard from "../features/worker/pages/WorkerDashboard";
import WorkerWorkHistoryPage from "../features/worker/pages/WorkerWorkHistoryPage";

import NotFoundPage from "../components/common/NotFoundPage";

const router = createBrowserRouter([
  // Public routes
  {
    path: "/",
    element: <PublicLayout />,
    children: [
      {
        index: true,
        element: <HomePage />,
      },
    ],
  },
  {
    path: "/login",
    element: <PublicLayout />,
    children: [
      {
        index: true,
        element: <LoginPage />,
      },
    ],
  },
  {
    path: "/register",
    element: <PublicLayout />,
    children: [
      {
        index: true,
        element: <RegistrationPage />,
      },
    ],
  },

  // Protected citizen routes
  {
    element: <ProtectedRoute allowedRoles={["CITIZEN"]} />,
    children: [
      {
        path: "/citizen",
        element: <PublicLayout />,
        children: [
          {
            path: "dashboard",
            element: <CitizenDashboard />,
          },
          {
            path: "report-issue",
            element: <ReportIssuePage />,
          },
          {
            path: "my-reports",
            element: <MyReportsPage />,
          },
          {
            path: "my-reports/:reportId",
            element: <ReportDetailsPage />,
          },
          {
            path: "map",
            element: <CitizenMapPage />,
          },
        ],
      },
    ],
  },

  // Protected admin routes
  {
    element: <ProtectedRoute allowedRoles={["ADMIN"]} />,
    children: [
      {
        path: "/admin",
        element: <PublicLayout />,
        children: [
          {
            path: "dashboard",
            element: <AdminDashboard />,
          },
          {
            path: "users",
            element: <UserManagementPage />,
          },
          {
            path: "department-memberships",
            element: <DepartmentMembershipPage />,
          },
        ],
      },
    ],
  },

  // Protected Department officer routes
  {
    element: <ProtectedRoute allowedRoles={["DEPARTMENT_OFFICER"]} />,
    children: [
      {
        path: "/officer",
        element: <PublicLayout />,
        children: [
          {
            path: "dashboard",
            element: <OfficerDashboard />,
          },
          {
            path: "field-workers",
            element: <FieldWorkerDirectoryPage />,
          },
          {
            path: "issues/:issueId",
            element: <OfficerIssueDetailsPage />,
          },
        ],
      },
    ],
  },

  // Protected Field Worker routes
  {
    element: <ProtectedRoute allowedRoles={["FIELD_WORKER"]} />,
    children: [
      {
        path: "/worker",
        element: <PublicLayout />,
        children: [
          {
            path: "dashboard",
            element: <WorkerDashboard />,
          },
          {
            path: "work-history",
            element: <WorkerWorkHistoryPage />,
          },
        ],
      },
    ],
  },

  // Catch-all route
  {
    path: "*",
    element: <PublicLayout />,
    children: [
      {
        path: "*",
        element: <NotFoundPage />,
      },
    ],
  },
]);

export default router;
