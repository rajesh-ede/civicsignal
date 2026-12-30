
import {
  Activity,
  AlertCircle,
  BarChart3,
  CheckCircle2,
  ClipboardList,
  FileText,
  RefreshCw,
  ShieldCheck,
  Users,
  TrendingUp,
} from "lucide-react";
import { Link } from "react-router-dom";
import useAdminDashboard from "../hooks/useAdminDashboard";

function StatCard({ title, value, description, icon: Icon, color }) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="text-xs font-semibold text-slate-500">
            {title}
          </p>

          <h3 className="mt-2 text-2xl font-bold tracking-tight text-slate-900">
            {value ?? 0}
          </h3>

          <p className="mt-1.5 text-[11px] leading-4 text-slate-500">
            {description}
          </p>
        </div>

        <div className={`shrink-0 rounded-lg p-2.5 ${color}`}>
          <Icon size={20} />
        </div>
      </div>
    </div>
  );
}

function DistributionCard({ title, distribution, color = "bg-blue-600" }) {
  const entries = Object.entries(distribution || {});
  const maximum = Math.max(...entries.map(([, value]) => value), 1);

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <h3 className="text-sm font-bold text-slate-900">
        {title}
      </h3>

      {entries.length === 0 ? (
        <div className="mt-5 rounded-lg bg-slate-50 px-3 py-5 text-center">
          <p className="text-xs text-slate-500">
            No statistics available.
          </p>
        </div>
      ) : (
        <div className="mt-5 space-y-4">
          {entries.map(([label, value]) => (
            <div key={label}>
              <div className="mb-1.5 flex items-center justify-between gap-3">
                <span className="text-xs font-medium capitalize text-slate-600">
                  {label.replaceAll("_", " ").toLowerCase()}
                </span>

                <span className="text-xs font-bold tabular-nums text-slate-900">
                  {value}
                </span>
              </div>

              <div className="h-2 overflow-hidden rounded-full bg-slate-100">
                <div
                  className={`h-full rounded-full transition-all duration-500 ${color}`}
                  style={{
                    width: `${Math.max(0, Math.min(100, (value / maximum) * 100))}%`,
                  }}
                />
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

function SectionHeading({ title, description }) {
  return (
    <div className="mb-4">
      <h2 className="text-lg font-bold text-slate-900">
        {title}
      </h2>

      {description && (
        <p className="mt-1 text-xs text-slate-500">
          {description}
        </p>
      )}
    </div>
  );
}

function AdminDashboard() {
  const {
    dashboard,
    isLoading,
    error,
    refreshDashboard,
  } = useAdminDashboard();

  if (isLoading && !dashboard) {
    return (
      <div className="flex min-h-[65vh] items-center justify-center bg-slate-50">
        <div className="text-center">
          <RefreshCw
            className="mx-auto animate-spin text-blue-700"
            size={30}
          />

          <p className="mt-3 text-sm font-medium text-slate-600">
            Loading admin dashboard...
          </p>
        </div>
      </div>
    );
  }

  if (error && !dashboard) {
    return (
      <div className="min-h-[65vh] bg-slate-50 px-4 py-10">
        <div className="mx-auto max-w-xl rounded-xl border border-red-200 bg-white p-6 shadow-sm">
          <AlertCircle className="text-red-600" size={28} />

          <h2 className="mt-3 font-bold text-slate-900">
            Unable to load dashboard
          </h2>

          <p className="mt-2 text-sm text-slate-600">
            {error}
          </p>

          <button
            type="button"
            onClick={refreshDashboard}
            className="mt-5 inline-flex items-center gap-2 rounded-lg bg-red-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-red-700"
          >
            <RefreshCw size={16} />
            Try Again
          </button>
        </div>
      </div>
    );
  }

  const stats = [
    {
      title: "Civic Issues",
      value: dashboard?.totalCivicIssues,
      description: "Total registered civic issues",
      icon: Activity,
      color: "bg-blue-50 text-blue-700",
    },
    {
      title: "Citizen Reports",
      value: dashboard?.totalCitizenReports,
      description: "Reports submitted by citizens",
      icon: FileText,
      color: "bg-purple-50 text-purple-700",
    },
    {
      title: "Assignments",
      value: dashboard?.totalAssignments,
      description: "Total field assignments",
      icon: ClipboardList,
      color: "bg-amber-50 text-amber-700",
    },
    {
      title: "Resolutions",
      value: dashboard?.totalResolutions,
      description: "Submitted resolutions",
      icon: CheckCircle2,
      color: "bg-emerald-50 text-emerald-700",
    },
    {
      title: "Users",
      value: dashboard?.totalUsers,
      description: "Registered platform users",
      icon: Users,
      color: "bg-indigo-50 text-indigo-700",
    },
  ];

  return (
    <section className="min-h-screen bg-slate-50 px-4 py-6 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-7xl">

        {/* Dashboard Header */}
        <div className="flex flex-col gap-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm sm:flex-row sm:items-center sm:justify-between">

          <div>
            <div className="flex items-center gap-2 text-xs font-bold tracking-wide text-blue-700">
              <ShieldCheck size={17} />
              CIVICSIGNAL ADMINISTRATION
            </div>

            <h1 className="mt-2 text-2xl font-bold tracking-tight text-slate-900">
              Admin Dashboard
            </h1>

            <p className="mt-1.5 text-sm text-slate-500">
              Monitor civic activities, users and resolution performance.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <Link
              to="/admin/users"
              className="inline-flex items-center justify-center gap-2 rounded-lg border border-slate-200 bg-white px-3.5 py-2.5 text-xs font-semibold text-slate-700 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700"
            >
              <Users size={16} />
              Manage Users
            </Link>

            <button
              type="button"
              onClick={refreshDashboard}
              disabled={isLoading}
              className="inline-flex items-center justify-center gap-2 rounded-lg bg-blue-700 px-3.5 py-2.5 text-xs font-semibold text-white transition hover:bg-blue-800 disabled:cursor-not-allowed disabled:opacity-60"
            >
              <RefreshCw
                size={16}
                className={isLoading ? "animate-spin" : ""}
              />
              Refresh
            </button>
          </div>
        </div>

        {/* Error Notification */}
        {error && (
          <div
            role="alert"
            className="mt-4 flex items-start gap-3 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700"
          >
            <AlertCircle size={18} className="mt-0.5 shrink-0" />
            <p>{error}</p>
          </div>
        )}

        {/* Statistics */}
        <div className="mt-6">
          <SectionHeading
            title="Platform Overview"
            description="A quick overview of CIVICSIGNAL platform activity."
          />

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5">
            {stats.map((stat) => (
              <StatCard key={stat.title} {...stat} />
            ))}
          </div>
        </div>

        {/* Issue Analytics */}
        <div className="mt-8">
          <SectionHeading
            title="Civic Issue Analytics"
            description="Understand issue progress and priority levels."
          />

          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <DistributionCard
              title="Issue Status Distribution"
              distribution={dashboard?.issueStatusDistribution}
              color="bg-blue-600"
            />

            <DistributionCard
              title="Issue Priority Distribution"
              distribution={dashboard?.issuePriorityDistribution}
              color="bg-orange-500"
            />
          </div>
        </div>

        {/* Workflow Analytics */}
        <div className="mt-8">
          <SectionHeading
            title="Workflow Analytics"
            description="Track reports, assignments and resolution progress."
          />

          <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
            <DistributionCard
              title="Report Status"
              distribution={dashboard?.reportStatusDistribution}
              color="bg-purple-600"
            />

            <DistributionCard
              title="Assignment Status"
              distribution={dashboard?.assignmentStatusDistribution}
              color="bg-amber-500"
            />

            <DistributionCard
              title="Resolution Status"
              distribution={dashboard?.resolutionStatusDistribution}
              color="bg-emerald-600"
            />
          </div>
        </div>

        {/* User Analytics */}
        <div className="mt-8">
          <SectionHeading
            title="User Analytics"
            description="Understand platform users and account activity."
          />

          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <DistributionCard
              title="User Role Distribution"
              distribution={dashboard?.userRoleDistribution}
              color="bg-indigo-600"
            />

            <DistributionCard
              title="Account Status Distribution"
              distribution={dashboard?.accountStatusDistribution}
              color="bg-teal-600"
            />
          </div>
        </div>

        {/* Platform Information */}
        <div className="mt-8 rounded-xl border border-blue-100 bg-blue-50 p-4 sm:p-5">
          <div className="flex items-start gap-3">
            <div className="rounded-lg bg-white p-2 text-blue-700">
              <TrendingUp size={19} />
            </div>

            <div>
              <h3 className="text-sm font-bold text-blue-900">
                Live Platform Analytics
              </h3>

              <p className="mt-1 text-xs leading-5 text-blue-800">
                Dashboard statistics are retrieved directly from the
                CIVICSIGNAL backend and reflect the current database records.
                Use Refresh to retrieve the latest statistics.
              </p>
            </div>
          </div>
        </div>

        {/* Footer */}
        <div className="mt-6 border-t border-slate-200 py-4 text-center">
          <p className="text-[11px] text-slate-400">
            CIVICSIGNAL · Administration and Platform Monitoring
          </p>
        </div>

      </div>
    </section>
  );
}

export default AdminDashboard;
