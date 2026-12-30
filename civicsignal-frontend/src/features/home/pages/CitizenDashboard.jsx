
import { Link } from "react-router-dom";
import {
  PlusCircle,
  FileText,
  MapPin,
  Bell,
  ArrowRight,
  Activity,
  CheckCircle2,
  Clock,
  ClipboardList,
  RefreshCw,
  AlertCircle,
  ShieldCheck,
  Building2,
} from "lucide-react";

import useCitizenDashboardStats from "../hooks/useCitizenDashboardStats";

function CitizenDashboard() {
  const { stats, isLoading, error, refreshStats } =
    useCitizenDashboardStats();

  const statisticCards = [
    {
      title: "Total Reports",
      value: stats.total,
      icon: ClipboardList,
      description: "Reports submitted by you",
      color: "blue",
      accent: "border-l-blue-600",
      iconStyle: "bg-blue-50 text-blue-700",
    },
    {
      title: "Resolved",
      value: stats.resolved,
      icon: CheckCircle2,
      description: "Successfully resolved reports",
      color: "green",
      accent: "border-l-green-600",
      iconStyle: "bg-green-50 text-green-700",
    },
    {
      title: "In Progress",
      value: stats.inProgress,
      icon: Activity,
      description: "Currently being addressed",
      color: "purple",
      accent: "border-l-purple-600",
      iconStyle: "bg-purple-50 text-purple-700",
    },
    {
      title: "Pending Review",
      value: stats.pending,
      icon: Clock,
      description: "Awaiting department action",
      color: "amber",
      accent: "border-l-amber-500",
      iconStyle: "bg-amber-50 text-amber-700",
    },
  ];

  const quickActions = [
    {
      title: "Report an Issue",
      description:
        "Submit a new civic complaint with its description, photo and location.",
      path: "/citizen/report-issue",
      action: "Create a report",
      icon: PlusCircle,
      iconStyle: "bg-blue-50 text-blue-700",
      hoverStyle: "hover:border-blue-300",
    },
    {
      title: "My Reports",
      description:
        "View your submitted reports and follow their resolution progress.",
      path: "/citizen/my-reports",
      action: "View your reports",
      icon: FileText,
      iconStyle: "bg-green-50 text-green-700",
      hoverStyle: "hover:border-green-300",
    },
    {
      title: "Civic Issue Map",
      description:
        "Explore reported civic issues and understand problems in your community.",
      path: "/citizen/map",
      action: "Explore the map",
      icon: MapPin,
      iconStyle: "bg-purple-50 text-purple-700",
      hoverStyle: "hover:border-purple-300",
    },
  ];

  return (
    <section className="min-h-screen bg-[#f7f8fa] px-4 py-8 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-7xl">

        {/* Welcome Header */}
        <div className="mb-8 flex flex-col justify-between gap-5 sm:flex-row sm:items-end">
          <div>
            <div className="mb-3 inline-flex items-center gap-2 rounded-full border border-blue-100 bg-blue-50 px-3 py-1.5 text-xs font-bold tracking-wide text-blue-700">
              <Building2 size={14} />
              CITIZEN PORTAL
            </div>

            <h1 className="text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl">
              Your Civic Dashboard
            </h1>

            <p className="mt-3 max-w-2xl text-sm leading-7 text-slate-600 sm:text-base">
              Welcome to CIVICSIGNAL. Report local problems, follow
              their progress and help make your community better.
            </p>
          </div>

          <Link
            to="/citizen/report-issue"
            className="inline-flex shrink-0 items-center justify-center gap-2 rounded-lg bg-blue-700 px-5 py-3 text-sm font-bold text-white shadow-sm transition hover:bg-blue-800"
          >
            <PlusCircle size={18} />
            Report New Issue
          </Link>
        </div>

        {/* Statistics */}
        <section className="mb-9">
          <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-xl font-bold text-slate-900">
                Your Activity Overview
              </h2>
              <p className="mt-1 text-sm text-slate-500">
                An overview of your submitted civic reports.
              </p>
            </div>

            <button
              type="button"
              onClick={refreshStats}
              disabled={isLoading}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
            >
              <RefreshCw
                size={15}
                className={isLoading ? "animate-spin" : ""}
              />
              Refresh
            </button>
          </div>

          {error && (
            <div className="mb-5 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-red-200 bg-red-50 p-4">
              <div className="flex items-center gap-2 text-sm text-red-700">
                <AlertCircle size={19} />
                {error}
              </div>

              <button
                type="button"
                onClick={refreshStats}
                className="text-sm font-bold text-red-700 underline"
              >
                Try again
              </button>
            </div>
          )}

          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            {statisticCards.map((item) => {
              const Icon = item.icon;

              return (
                <article
                  key={item.title}
                  className={`rounded-xl border border-slate-200 border-l-4 ${item.accent} bg-white p-5 shadow-sm transition hover:shadow-md`}
                >
                  <div className="flex items-center justify-between">
                    <div className={`flex h-11 w-11 items-center justify-center rounded-xl ${item.iconStyle}`}>
                      <Icon size={22} />
                    </div>

                    <span className="text-3xl font-extrabold tabular-nums text-slate-900">
                      {isLoading ? "—" : item.value}
                    </span>
                  </div>

                  <h3 className="mt-5 text-base font-bold text-slate-900">
                    {item.title}
                  </h3>

                  <p className="mt-1 text-xs leading-5 text-slate-500">
                    {item.description}
                  </p>
                </article>
              );
            })}
          </div>
        </section>

        {/* Quick Actions */}
        <section className="mb-9">
          <div className="mb-5">
            <h2 className="text-xl font-bold text-slate-900">
              Quick Actions
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              Everything you need to manage your civic reports.
            </p>
          </div>

          <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
            {quickActions.map((action) => {
              const Icon = action.icon;

              return (
                <Link
                  key={action.title}
                  to={action.path}
                  className={`group rounded-xl border border-slate-200 bg-white p-6 shadow-sm transition duration-200 hover:-translate-y-1 hover:shadow-md ${action.hoverStyle}`}
                >
                  <div className="flex items-center justify-between">
                    <div className={`flex h-12 w-12 items-center justify-center rounded-xl ${action.iconStyle}`}>
                      <Icon size={24} />
                    </div>

                    <ArrowRight
                      size={19}
                      className="text-slate-400 transition group-hover:translate-x-1 group-hover:text-blue-700"
                    />
                  </div>

                  <h3 className="mt-5 text-lg font-bold text-slate-900">
                    {action.title}
                  </h3>

                  <p className="mt-2 min-h-12 text-sm leading-6 text-slate-600">
                    {action.description}
                  </p>

                  <span className="mt-5 inline-flex items-center gap-2 text-sm font-bold text-blue-700">
                    {action.action}
                    <ArrowRight size={16} />
                  </span>
                </Link>
              );
            })}
          </div>
        </section>

        {/* Information Panels */}
        <section className="grid gap-5 lg:grid-cols-2">

          {/* Workflow */}
          <div className="rounded-xl border border-slate-200 bg-white p-6">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-blue-50 text-blue-700">
                <Activity size={21} />
              </div>

              <div>
                <h2 className="font-bold text-slate-900">
                  How CIVICSIGNAL Works
                </h2>
                <p className="text-xs text-slate-500">
                  From reporting to resolution
                </p>
              </div>
            </div>

            <ol className="mt-6 space-y-5">
              {[
                "Report a civic issue with its location and details.",
                "The relevant department reviews your report.",
                "A field worker is assigned to address the problem.",
                "The department reviews and approves the resolution.",
              ].map((step, index) => (
                <li key={step} className="flex items-start gap-3">
                  <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-blue-50 text-xs font-bold text-blue-700">
                    {index + 1}
                  </span>

                  <p className="pt-1 text-sm leading-6 text-slate-600">
                    {step}
                  </p>
                </li>
              ))}
            </ol>
          </div>

          {/* Citizen Information */}
          <div className="flex flex-col rounded-xl border border-blue-100 bg-blue-50/70 p-6">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-white text-blue-700">
                <ShieldCheck size={21} />
              </div>

              <div>
                <h2 className="font-bold text-slate-900">
                  Your Voice Matters
                </h2>
                <p className="text-xs text-slate-500">
                  Stay connected with your community
                </p>
              </div>
            </div>

            <p className="mt-5 text-sm leading-7 text-slate-600">
              Every civic report helps bring attention to problems
              affecting your neighbourhood. Keep track of your reports
              and check notifications for important updates.
            </p>

            <div className="mt-6 flex items-start gap-3 rounded-lg border border-blue-100 bg-white p-4">
              <Bell size={20} className="mt-0.5 shrink-0 text-blue-700" />

              <div>
                <p className="text-sm font-bold text-slate-800">
                  Stay informed
                </p>
                <p className="mt-1 text-xs leading-5 text-slate-500">
                  Check your notifications to follow changes to your reports.
                </p>
              </div>
            </div>

            <Link
              to="/citizen/my-reports"
              className="mt-auto inline-flex items-center gap-2 pt-6 text-sm font-bold text-blue-700 hover:text-blue-900"
            >
              Review My Reports
              <ArrowRight size={17} />
            </Link>
          </div>
        </section>

      </div>
    </section>
  );
}

export default CitizenDashboard;
