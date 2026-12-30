
import {
  Users,
  Search,
  RefreshCw,
  Building2,
  Mail,
  UserRound,
  AlertCircle,
  CheckCircle2,
  UserCheck,
  HardHat,
} from "lucide-react";

import useFieldWorkers from "../hooks/useFieldWorkers";

function SummaryCard({ title, value, icon: Icon, iconStyle, subtitle }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-center justify-between gap-3">
        <div>
          <p className="text-sm font-medium text-slate-500">{title}</p>
          <p className="mt-3 text-3xl font-bold tracking-tight text-slate-900">
            {value}
          </p>
          <p className="mt-1 text-xs text-slate-400">{subtitle}</p>
        </div>

        <div className={`rounded-xl p-3 ${iconStyle}`}>
          <Icon size={23} />
        </div>
      </div>
    </div>
  );
}

function FieldWorkerDirectoryPage() {
  const {
    departments,
    workers,
    filteredWorkers,
    selectedDepartmentId,
    searchTerm,
    isLoading,
    error,
    setSearchTerm,
    selectDepartment,
    refreshWorkers,
  } = useFieldWorkers();

  const selectedDepartment = departments.find(
    (department) => department.id === selectedDepartmentId
  );

  return (
    <section className="min-h-screen bg-slate-50 px-4 py-7 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-7xl space-y-7">

        {/* Page Header */}
        <div className="flex flex-col gap-5 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <div className="inline-flex items-center gap-2 rounded-lg bg-blue-50 px-3 py-1.5 text-xs font-bold tracking-wider text-blue-700">
              <Building2 size={15} />
              DEPARTMENT OPERATIONS
            </div>

            <h1 className="mt-3 text-3xl font-bold tracking-tight text-slate-900 sm:text-4xl">
              Field Worker Directory
            </h1>

            <p className="mt-2 max-w-xl text-sm leading-6 text-slate-500">
              View and monitor field workers assigned to your department.
              Coordinate your workforce to support efficient civic issue
              resolution.
            </p>
          </div>

          <button
            onClick={refreshWorkers}
            disabled={isLoading}
            className="inline-flex min-h-11 items-center justify-center gap-2 self-start rounded-xl border border-slate-200 bg-white px-5 py-3 text-sm font-semibold text-slate-700 shadow-sm transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60 sm:self-auto"
          >
            <RefreshCw
              size={17}
              className={isLoading ? "animate-spin" : ""}
            />
            Refresh Directory
          </button>
        </div>

        {/* Department Selector */}
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
          <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <div className="flex items-center gap-2">
                <div className="rounded-lg bg-blue-50 p-2 text-blue-700">
                  <Building2 size={19} />
                </div>

                <h2 className="text-base font-bold text-slate-900">
                  Department Selection
                </h2>
              </div>

              <p className="mt-2 text-sm text-slate-500">
                Select a department to view its active field workers.
              </p>
            </div>

            <div className="w-full sm:max-w-xs">
              <label
                htmlFor="worker-department"
                className="mb-1.5 block text-xs font-semibold text-slate-600"
              >
                Your Department
              </label>

              <select
                id="worker-department"
                value={selectedDepartmentId}
                onChange={(event) => selectDepartment(event.target.value)}
                disabled={isLoading || departments.length === 0}
                className="min-h-11 w-full rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100 disabled:bg-slate-50"
              >
                {departments.length === 0 && (
                  <option value="">No department available</option>
                )}

                {departments.map((department) => (
                  <option key={department.id} value={department.id}>
                    {department.name}
                    {department.primary ? " (Primary)" : ""}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {selectedDepartment && (
            <div className="mt-5 flex flex-wrap items-center gap-2 border-t border-slate-100 pt-4">
              <span className="text-xs font-semibold text-slate-500">
                Active Department:
              </span>

              <span className="rounded-full bg-blue-50 px-3 py-1 text-xs font-bold text-blue-700">
                {selectedDepartment.name}
              </span>

              <span className="text-xs text-slate-400">
                {selectedDepartment.code}
              </span>

              {selectedDepartment.primary && (
                <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2.5 py-1 text-[11px] font-bold text-emerald-700">
                  <CheckCircle2 size={12} />
                  Primary
                </span>
              )}
            </div>
          )}
        </div>

        {/* Summary Cards */}
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <SummaryCard
            title="Department Field Workers"
            value={workers.length}
            icon={Users}
            iconStyle="bg-blue-50 text-blue-700"
            subtitle="Active department memberships"
          />

          <SummaryCard
            title="Matching Workers"
            value={filteredWorkers.length}
            icon={UserCheck}
            iconStyle="bg-emerald-50 text-emerald-700"
            subtitle="Based on current search"
          />
        </div>

        {/* Directory Content */}
        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">

          {/* Section Header */}
          <div className="border-b border-slate-100 px-5 py-5 sm:px-6">
            <div className="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
              <div>
                <div className="flex items-center gap-2">
                  <div className="rounded-lg bg-blue-50 p-2 text-blue-700">
                    <HardHat size={19} />
                  </div>

                  <h2 className="text-lg font-bold text-slate-900">
                    Department Workforce
                  </h2>
                </div>

                <p className="mt-2 text-sm text-slate-500">
                  Field workers with active membership in your department.
                </p>
              </div>

              <div className="relative w-full lg:max-w-sm">
                <Search
                  size={17}
                  className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400"
                />

                <input
                  type="search"
                  value={searchTerm}
                  onChange={(event) => setSearchTerm(event.target.value)}
                  placeholder="Search by name or email..."
                  className="min-h-11 w-full rounded-xl border border-slate-200 bg-white py-2.5 pl-10 pr-4 text-sm text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                />
              </div>
            </div>
          </div>

          {/* Error State */}
          {error && (
            <div className="m-5 flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
              <AlertCircle size={20} className="mt-0.5 shrink-0" />

              <div>
                <p className="font-semibold">Unable to load directory</p>
                <p className="mt-1">{error}</p>

                <button
                  onClick={refreshWorkers}
                  className="mt-3 font-bold underline underline-offset-2"
                >
                  Try again
                </button>
              </div>
            </div>
          )}

          {/* Loading State */}
          {isLoading && (
            <div className="flex min-h-64 flex-col items-center justify-center">
              <RefreshCw
                size={30}
                className="animate-spin text-blue-700"
              />

              <p className="mt-3 text-sm font-medium text-slate-500">
                Loading field workers...
              </p>
            </div>
          )}

          {/* Worker List */}
          {!isLoading && !error && filteredWorkers.length > 0 && (
            <div className="divide-y divide-slate-100">
              {filteredWorkers.map((worker) => (
                <div
                  key={worker.id}
                  className="flex flex-col gap-4 px-5 py-5 transition hover:bg-slate-50/70 sm:flex-row sm:items-center sm:justify-between sm:px-6"
                >
                  <div className="flex min-w-0 items-center gap-4">
                    <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-blue-50 text-blue-700">
                      <UserRound size={23} />
                    </div>

                    <div className="min-w-0">
                      <h3 className="truncate font-bold text-slate-900">
                        {worker.userFullName || "Unnamed Worker"}
                      </h3>

                      <p className="mt-1 flex items-center gap-1.5 break-all text-sm text-slate-500">
                        <Mail size={14} className="shrink-0" />
                        {worker.userEmail || "Email unavailable"}
                      </p>

                      <p className="mt-1 text-xs text-slate-400">
                        Field Worker
                      </p>
                    </div>
                  </div>

                  <div className="flex items-center gap-2 pl-16 sm:pl-0">
                    <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-50 px-3 py-1.5 text-xs font-bold text-emerald-700">
                      <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
                      Active Member
                    </span>
                  </div>
                </div>
              ))}
            </div>
          )}

          {/* Empty State */}
          {!isLoading && !error && filteredWorkers.length === 0 && (
            <div className="flex flex-col items-center justify-center px-5 py-16 text-center">
              <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-slate-100 text-slate-400">
                <Users size={32} />
              </div>

              <h3 className="mt-4 font-bold text-slate-800">
                {workers.length === 0
                  ? "No field workers found"
                  : "No matching workers"}
              </h3>

              <p className="mt-2 max-w-sm text-sm leading-6 text-slate-500">
                {workers.length === 0
                  ? "There are currently no active field workers in this department."
                  : "Try searching with another name or email address."}
              </p>
            </div>
          )}
        </div>

        {/* Information */}
        <div className="flex items-start gap-3 rounded-2xl border border-blue-100 bg-blue-50/60 p-5">
          <Building2 size={20} className="mt-0.5 shrink-0 text-blue-700" />

          <div>
            <h3 className="text-sm font-bold text-slate-800">
              Workforce Management
            </h3>

            <p className="mt-1 text-xs leading-5 text-slate-600">
              This directory displays active field worker memberships for
              your authorized department. You can assign eligible workers
              to civic issues through the issue review workflow.
            </p>
          </div>
        </div>
      </div>
    </section>
  );
}

export default FieldWorkerDirectoryPage;
