
import { useState } from "react";
import { Link, NavLink, useNavigate } from "react-router-dom";
import {
  Menu,
  X,
  Building2,
  ArrowRight,
  LayoutDashboard,
  FilePlus,
  FileText,
  LogOut,
  UserCircle,
  MapPinned,
  Users,
    ClipboardList,
} from "lucide-react";

import useAuth from "../../hooks/useAuth";
import NotificationBell from "../../features/notifications/components/NotificationBell";

function Navbar() {
  const [isMenuOpen, setIsMenuOpen] = useState(false);

  const { user, isAuthenticated, logout } = useAuth();
  const navigate = useNavigate();

  const closeMenu = () => setIsMenuOpen(false);

  const handleLogout = () => {
    logout();
    closeMenu();
    navigate("/login", { replace: true });
  };

  const publicLinks = [
    { label: "Home", path: "/" },
    { label: "Features", path: "/#features" },
    { label: "How It Works", path: "/#how-it-works" },
  ];

  const roleLinks = {
    CITIZEN: [
      {
        label: "Dashboard",
        path: "/citizen/dashboard",
        icon: LayoutDashboard,
      },
      {
        label: "Report Issue",
        path: "/citizen/report-issue",
        icon: FilePlus,
      },
      {
        label: "My Reports",
        path: "/citizen/my-reports",
        icon: FileText,
      },
      {
        label: "City Map",
        path: "/citizen/map",
        icon: MapPinned,
      },
    ],

   ADMIN: [
  {
    label: "Dashboard",
    path: "/admin/dashboard",
    icon: LayoutDashboard,
  },
  {
    label: "User Management",
    path: "/admin/users",
    icon: Users,
  },
  {
    label: "Department Memberships",
    path: "/admin/department-memberships",
    icon: Building2,
  },
],

    DEPARTMENT_OFFICER: [
      {
        label: "Dashboard",
        path: "/officer/dashboard",
        icon: LayoutDashboard,
      },
      {
    label: "Field Workers",
    path: "/officer/field-workers",
    icon: Users,
  },
    ],

    FIELD_WORKER: [
      {
        label: "Dashboard",
        path: "/worker/dashboard",
        icon: LayoutDashboard,
      },
      {
    label: "Work History",
    path: "/worker/work-history",
    icon: ClipboardList,
  },
    ],
  };

  const navigationLinks = isAuthenticated
    ? roleLinks[user?.role] || []
    : publicLinks;

  const linkClass = ({ isActive }) =>
    `flex items-center gap-2 rounded-lg px-3.5 py-2.5 text-sm font-semibold transition-colors ${
      isActive
        ? "bg-blue-50 text-blue-700"
        : "text-slate-600 hover:bg-slate-50 hover:text-blue-700"
    }`;

  return (
    <header className="sticky top-0 z-50 border-b border-slate-200 bg-white">
      <nav
        className="mx-auto flex max-w-7xl items-center justify-between px-4 py-4 sm:px-6 lg:px-8"
        aria-label="Main navigation"
      >
        {/* Brand */}
        <Link
          to="/"
          onClick={closeMenu}
          className="flex shrink-0 items-center gap-3"
        >
          <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-blue-700 text-white">
            <Building2 size={27} />
          </div>

          <div className="leading-tight">
            <div className="text-xl font-extrabold tracking-tight text-slate-900 sm:text-2xl">
              CIVIC<span className="text-blue-700">SIGNAL</span>
            </div>

            <p className="mt-1 text-[10px] font-semibold tracking-[1.7px] text-slate-500">
              SMARTER CITIES. BETTER LIVING.
            </p>
          </div>
        </Link>

        {/* Desktop Navigation */}
        <div className="hidden items-center gap-1.5 lg:flex">
          {navigationLinks.map((link) => {
            const Icon = link.icon;

            return isAuthenticated ? (
              <NavLink
                key={link.label}
                to={link.path}
                className={linkClass}
              >
                <Icon size={18} />
                {link.label}
              </NavLink>
            ) : (
              <a
                key={link.label}
                href={link.path}
                className="rounded-lg px-3.5 py-2.5 text-sm font-semibold text-slate-600 transition-colors hover:bg-slate-50 hover:text-blue-700"
              >
                {link.label}
              </a>
            );
          })}
        </div>

        {/* Desktop Account Actions */}
        <div className="hidden items-center gap-3 lg:flex">
          {isAuthenticated ? (
            <>
              <NotificationBell />

              <div className="flex max-w-40 items-center gap-2 border-l border-slate-200 pl-3">
                <UserCircle size={23} className="shrink-0 text-blue-700" />

                <span className="truncate text-sm font-semibold text-slate-700">
                  {user?.fullName}
                </span>
              </div>

              <button
                type="button"
                onClick={handleLogout}
                className="flex items-center gap-2 rounded-lg border border-slate-200 px-3.5 py-2.5 text-sm font-semibold text-slate-600 transition hover:border-red-200 hover:bg-red-50 hover:text-red-600"
              >
                <LogOut size={17} />
                Logout
              </button>
            </>
          ) : (
            <>
              <Link
                to="/login"
                className="rounded-lg px-4 py-2.5 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 hover:text-blue-700"
              >
                Login
              </Link>

              <Link
                to="/register"
                className="flex items-center gap-2 rounded-lg bg-blue-700 px-4 py-3 text-sm font-semibold text-white transition hover:bg-blue-800"
              >
                Get Started
                <ArrowRight size={17} />
              </Link>
            </>
          )}
        </div>

        {/* Mobile Menu Button */}
        <button
          type="button"
          onClick={() => setIsMenuOpen((previous) => !previous)}
          className="rounded-lg p-2 text-slate-700 transition hover:bg-slate-100 lg:hidden"
          aria-label={isMenuOpen ? "Close navigation" : "Open navigation"}
          aria-expanded={isMenuOpen}
          aria-controls="mobile-navigation"
        >
          {isMenuOpen ? <X size={25} /> : <Menu size={25} />}
        </button>
      </nav>

      {/* Mobile Navigation */}
      {isMenuOpen && (
        <div
          id="mobile-navigation"
          className="border-t border-slate-200 bg-white px-4 py-4 sm:px-6 lg:hidden"
        >
          <div className="mx-auto flex max-w-7xl flex-col gap-2">
            {navigationLinks.map((link) => {
              const Icon = link.icon;

              return isAuthenticated ? (
                <NavLink
                  key={link.label}
                  to={link.path}
                  onClick={closeMenu}
                  className={linkClass}
                >
                  <Icon size={19} />
                  {link.label}
                </NavLink>
              ) : (
                <a
                  key={link.label}
                  href={link.path}
                  onClick={closeMenu}
                  className="rounded-lg px-3 py-3 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 hover:text-blue-700"
                >
                  {link.label}
                </a>
              );
            })}

            {isAuthenticated ? (
              <>
                <div className="my-2 flex items-center justify-between border-t border-slate-100 pt-4">
                  <span className="text-sm font-semibold text-slate-600">
                    Notifications
                  </span>
                  <NotificationBell />
                </div>

                <div className="flex items-center gap-2 rounded-lg bg-slate-50 px-3 py-3 text-sm font-semibold text-slate-700">
                  <UserCircle size={21} className="text-blue-700" />
                  <span className="truncate">{user?.fullName}</span>
                </div>

                <button
                  type="button"
                  onClick={handleLogout}
                  className="mt-1 flex items-center gap-3 rounded-lg px-3 py-3 text-left text-sm font-semibold text-red-600 transition hover:bg-red-50"
                >
                  <LogOut size={19} />
                  Logout
                </button>
              </>
            ) : (
              <div className="mt-2 flex flex-col gap-2 border-t border-slate-100 pt-4">
                <Link
                  to="/login"
                  onClick={closeMenu}
                  className="rounded-lg px-3 py-3 text-sm font-semibold text-slate-700 hover:bg-slate-50"
                >
                  Login
                </Link>

                <Link
                  to="/register"
                  onClick={closeMenu}
                  className="flex items-center justify-center gap-2 rounded-lg bg-blue-700 px-4 py-3 text-sm font-semibold text-white hover:bg-blue-800"
                >
                  Get Started
                  <ArrowRight size={17} />
                </Link>
              </div>
            )}
          </div>
        </div>
      )}
    </header>
  );
}

export default Navbar;
