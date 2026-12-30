import { useState } from "react";
import {
  ArrowLeft,
  Users,
  RefreshCw,
  ShieldCheck,
  UserCheck,
  UserX,
  AlertCircle,
  ChevronLeft,
  ChevronRight,
  Search,
  UserRound,
  ShieldAlert,
} from "lucide-react";
import { Link } from "react-router-dom";

import useUsers from "../hooks/useUsers";
import userService from "../services/userService";
import useAuth from "../../../hooks/useAuth";

const ROLES = [
  "CITIZEN",
  "ADMIN",
  "DEPARTMENT_OFFICER",
  "FIELD_WORKER",
];

const STATUSES = ["ACTIVE", "INACTIVE", "SUSPENDED"];

function getStatusStyle(status) {
  const styles = {
    ACTIVE: "bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200",
    INACTIVE: "bg-slate-100 text-slate-600 ring-1 ring-slate-200",
    SUSPENDED: "bg-red-50 text-red-700 ring-1 ring-red-200",
  };

  return styles[status] || "bg-slate-100 text-slate-600";
}

function formatLabel(value) {
  return value?.replaceAll("_", " ") || "—";
}

function SummaryCard({ title, value, description, icon: Icon, iconStyle }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-center justify-between gap-4">
        <div>
          <p className="text-sm font-medium text-slate-500">{title}</p>
          <p className="mt-2 text-3xl font-bold tracking-tight text-slate-900">
            {value}
          </p>
          <p className="mt-1 text-xs text-slate-500">{description}</p>
        </div>

        <div className={`rounded-xl p-3 ${iconStyle}`}>
          <Icon size={23} />
        </div>
      </div>
    </div>
  );
}

function UserManagementPage() {
  const {
    users,
    isLoading,
    error,
    role,
    status,
    currentPage,
    totalPages,
    totalElements,
    filterByRole,
    filterByStatus,
    goToPage,
    refreshUsers,
  } = useUsers();

  const { user: currentUser } = useAuth();

  const [updatingId, setUpdatingId] = useState(null);
  const [actionError, setActionError] = useState("");

  const handleRoleChange = async (userId, newRole) => {
    try {
      setUpdatingId(userId);
      setActionError("");

      await userService.changeUserRole(userId, newRole);
      await refreshUsers();
    } catch (err) {
      setActionError(
        err.response?.data?.message || "Unable to update user role."
      );
    } finally {
      setUpdatingId(null);
    }
  };

  const handleStatusChange = async (userId, newStatus) => {
    try {
      setUpdatingId(userId);
      setActionError("");

      await userService.changeUserStatus(userId, newStatus);
      await refreshUsers();
    } catch (err) {
      setActionError(
        err.response?.data?.message || "Unable to update account status."
      );
    } finally {
      setUpdatingId(null);
    }
  };

  return (
    <section className="min-h-screen bg-slate-50 px-4 py-7 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-7xl">

        {/* Page Header */}
        <div className="flex flex-col gap-5 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <Link
              to="/admin/dashboard"
              className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-slate-500 transition hover:text-blue-700"
            >
              <ArrowLeft size={16} />
              Back to Dashboard
            </Link>

            <div className="flex items-center gap-2 text-xs font-bold tracking-widest text-blue-700">
              <ShieldCheck size={17} />
              ADMINISTRATION
            </div>

            <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-900 sm:text-4xl">
              User Management
            </h1>

            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-500">
              Manage platform members, assign responsibilities, and control
              account access from one place.
            </p>
          </div>

          <button
            onClick={refreshUsers}
            disabled={isLoading}
            className="inline-flex min-h-11 items-center justify-center gap-2 self-start rounded-xl bg-blue-700 px-5 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-blue-800 disabled:cursor-not-allowed disabled:opacity-60 sm:self-auto"
          >
            <RefreshCw
              size={17}
              className={isLoading ? "animate-spin" : ""}
            />
            Refresh Users
          </button>
        </div>

        {/* Summary Cards */}
        <div className="mt-8 grid grid-cols-1 gap-4 sm:grid-cols-2">
          <SummaryCard
            title="Total Registered Users"
            value={totalElements}
            description="Users registered on the platform"
            icon={Users}
            iconStyle="bg-blue-50 text-blue-700"
          />

          <SummaryCard
            title="Users on This Page"
            value={users.length}
            description="Currently displayed user records"
            icon={UserCheck}
            iconStyle="bg-emerald-50 text-emerald-700"
          />
        </div>

        {/* Filters */}
        <div className="mt-7 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
          <div className="flex items-center gap-3">
            <div className="rounded-xl bg-slate-100 p-2.5 text-slate-700">
              <Search size={19} />
            </div>

            <div>
              <h2 className="font-bold text-slate-900">Filter Users</h2>
              <p className="mt-0.5 text-xs text-slate-500">
                Narrow the user list by role or account status.
              </p>
            </div>
          </div>

          <div className="mt-5 grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label
                htmlFor="role-filter"
                className="mb-2 block text-sm font-semibold text-slate-700"
              >
                User Role
              </label>

              <select
                id="role-filter"
                value={role}
                onChange={(event) => filterByRole(event.target.value)}
                className="min-h-11 w-full rounded-xl border border-slate-200 bg-white px-3 py-3 text-sm text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
              >
                <option value="">All Roles</option>
                {ROLES.map((item) => (
                  <option key={item} value={item}>
                    {formatLabel(item)}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label
                htmlFor="status-filter"
                className="mb-2 block text-sm font-semibold text-slate-700"
              >
                Account Status
              </label>

              <select
                id="status-filter"
                value={status}
                onChange={(event) => filterByStatus(event.target.value)}
                className="min-h-11 w-full rounded-xl border border-slate-200 bg-white px-3 py-3 text-sm text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
              >
                <option value="">All Statuses</option>
                {STATUSES.map((item) => (
                  <option key={item} value={item}>
                    {item}
                  </option>
                ))}
              </select>
            </div>
          </div>
        </div>

        {/* Action Error */}
        {actionError && (
          <div className="mt-5 flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
            <AlertCircle size={19} className="mt-0.5 shrink-0" />
            <p>{actionError}</p>
          </div>
        )}

        {/* Loading */}
        {isLoading && (
          <div className="mt-7 flex min-h-48 flex-col items-center justify-center rounded-2xl border border-slate-200 bg-white">
            <RefreshCw className="animate-spin text-blue-700" size={30} />
            <p className="mt-3 text-sm font-medium text-slate-500">
              Loading platform users...
            </p>
          </div>
        )}

        {/* Fetch Error */}
        {!isLoading && error && (
          <div className="mt-7 rounded-2xl border border-red-200 bg-white p-6">
            <div className="flex items-start gap-3">
              <AlertCircle className="mt-0.5 shrink-0 text-red-600" size={22} />
              <div>
                <h3 className="font-bold text-slate-900">
                  Unable to load users
                </h3>
                <p className="mt-1 text-sm text-red-600">{error}</p>

                <button
                  onClick={refreshUsers}
                  className="mt-4 rounded-xl bg-red-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-red-700"
                >
                  Try Again
                </button>
              </div>
            </div>
          </div>
        )}

        {/* User Management Table */}
        {!isLoading && !error && (
          <div className="mt-7 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
            <div className="flex flex-col gap-3 border-b border-slate-100 px-5 py-5 sm:flex-row sm:items-center sm:justify-between sm:px-6">
              <div>
                <h2 className="text-lg font-bold text-slate-900">
                  Registered Platform Users
                </h2>
                <p className="mt-1 text-sm text-slate-500">
                  Manage roles and account permissions.
                </p>
              </div>

              <div className="inline-flex w-fit items-center gap-2 rounded-lg bg-slate-100 px-3 py-2 text-xs font-semibold text-slate-600">
                <Users size={15} />
                {totalElements} Total Records
              </div>
            </div>

            {users.length === 0 ? (
              <div className="px-5 py-14 text-center">
                <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-slate-100 text-slate-400">
                  <UserX size={28} />
                </div>

                <h3 className="mt-4 font-bold text-slate-800">
                  No users found
                </h3>

                <p className="mt-1 text-sm text-slate-500">
                  Try changing the selected filters.
                </p>
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full min-w-[900px] text-left">
                  <thead className="bg-slate-50">
                    <tr className="text-xs font-bold uppercase tracking-wider text-slate-500">
                      <th className="px-5 py-4">User Information</th>
                      <th className="px-5 py-4">Phone</th>
                      <th className="px-5 py-4">Role</th>
                      <th className="px-5 py-4">Account Status</th>
                      <th className="px-5 py-4">Registered</th>
                      <th className="px-5 py-4">Actions</th>
                    </tr>
                  </thead>

                  <tbody className="divide-y divide-slate-100">
                    {users.map((item) => {
                      const isSelf = item.id === currentUser?.id;
                      const isUpdating = updatingId === item.id;

                      return (
                        <tr
                          key={item.id}
                          className="transition hover:bg-slate-50/80"
                        >
                          <td className="px-5 py-4">
                            <div className="flex items-center gap-3">
                              <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-blue-50 text-blue-700">
                                <UserRound size={19} />
                              </div>

                              <div className="min-w-0">
                                <p className="font-semibold text-slate-900">
                                  {item.fullName}
                                  {isSelf && (
                                    <span className="ml-2 inline-flex rounded-md bg-blue-50 px-2 py-0.5 text-[10px] font-bold uppercase text-blue-700">
                                      You
                                    </span>
                                  )}
                                </p>

                                <p className="mt-1 break-all text-xs text-slate-500">
                                  {item.email}
                                </p>
                              </div>
                            </div>
                          </td>

                          <td className="px-5 py-4 text-sm text-slate-600">
                            {item.phoneNumber || "—"}
                          </td>

                          <td className="px-5 py-4">
                            <select
                              value={item.role}
                              disabled={isSelf || isUpdating}
                              onChange={(event) =>
                                handleRoleChange(item.id, event.target.value)
                              }
                              className="max-w-[190px] rounded-lg border border-slate-200 bg-white px-2.5 py-2 text-xs font-semibold text-slate-700 outline-none transition focus:border-blue-500 disabled:cursor-not-allowed disabled:bg-slate-100"
                              title={
                                isSelf
                                  ? "You cannot change your own role here."
                                  : "Change user role"
                              }
                            >
                              {ROLES.map((itemRole) => (
                                <option key={itemRole} value={itemRole}>
                                  {formatLabel(itemRole)}
                                </option>
                              ))}
                            </select>
                          </td>

                          <td className="px-5 py-4">
                            <span
                              className={`inline-flex rounded-full px-3 py-1.5 text-[11px] font-bold ${getStatusStyle(item.status)}`}
                            >
                              {item.status}
                            </span>
                          </td>

                          <td className="px-5 py-4 text-sm text-slate-500">
                            {item.createdAt
                              ? new Date(item.createdAt).toLocaleDateString(
                                  "en-IN"
                                )
                              : "—"}
                          </td>

                          <td className="px-5 py-4">
                            <div className="flex items-center gap-2">
                              <select
                                value={item.status}
                                disabled={isSelf || isUpdating}
                                onChange={(event) =>
                                  handleStatusChange(
                                    item.id,
                                    event.target.value
                                  )
                                }
                                className="rounded-lg border border-slate-200 bg-white px-2.5 py-2 text-xs font-semibold text-slate-700 outline-none transition focus:border-blue-500 disabled:cursor-not-allowed disabled:bg-slate-100"
                                title={
                                  isSelf
                                    ? "You cannot change your own account status here."
                                    : "Change account status"
                                }
                              >
                                {STATUSES.map((itemStatus) => (
                                  <option key={itemStatus} value={itemStatus}>
                                    {itemStatus}
                                  </option>
                                ))}
                              </select>

                              {isUpdating && (
                                <RefreshCw
                                  size={15}
                                  className="animate-spin text-blue-700"
                                />
                              )}

                              {isSelf && (
                                <span title="Your own account is protected">
                                  <ShieldAlert
                                    size={17}
                                    className="text-slate-400"
                                  />
                                </span>
                              )}
                            </div>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}

            {/* Pagination */}
            {totalPages > 1 && (
              <div className="flex flex-col gap-4 border-t border-slate-100 px-5 py-4 sm:flex-row sm:items-center sm:justify-between sm:px-6">
                <p className="text-sm text-slate-500">
                  Page <span className="font-semibold text-slate-800">{currentPage + 1}</span> of{" "}
                  <span className="font-semibold text-slate-800">{totalPages}</span>
                </p>

                <div className="flex gap-2">
                  <button
                    onClick={() => goToPage(currentPage - 1)}
                    disabled={currentPage === 0}
                    className="inline-flex min-h-10 items-center gap-1 rounded-xl border border-slate-200 px-3 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                  >
                    <ChevronLeft size={16} />
                    Previous
                  </button>

                  <button
                    onClick={() => goToPage(currentPage + 1)}
                    disabled={currentPage >= totalPages - 1}
                    className="inline-flex min-h-10 items-center gap-1 rounded-xl border border-slate-200 px-3 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                  >
                    Next
                    <ChevronRight size={16} />
                  </button>
                </div>
              </div>
            )}
          </div>
        )}

        {/* Security Note */}
        <div className="mt-6 flex items-start gap-3 rounded-2xl border border-blue-100 bg-blue-50/60 p-4">
          <ShieldCheck className="mt-0.5 shrink-0 text-blue-700" size={20} />
          <div>
            <p className="text-sm font-semibold text-slate-800">
              Account security
            </p>
            <p className="mt-1 text-xs leading-5 text-slate-600">
              Your own account role and status cannot be modified from this
              page. Changes to other users are applied through the platform's
              administrative controls.
            </p>
          </div>
        </div>
      </div>
    </section>
  );
}

export default UserManagementPage;