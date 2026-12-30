
import {
  Building2,
  ArrowUpRight,
  ShieldCheck,
  MapPin,
} from "lucide-react";

import { Link } from "react-router-dom";

function Footer() {
  return (
    <footer className="border-t border-slate-800 bg-slate-950 text-slate-300">
      <div className="mx-auto max-w-7xl px-5 py-12 sm:px-6 lg:px-8">

        {/* Main Footer Content */}
        <div className="grid gap-10 sm:grid-cols-2 lg:grid-cols-3">

          {/* Brand */}
          <div>
            <Link to="/" className="inline-flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-blue-600 text-white">
                <Building2 size={24} />
              </div>

              <div>
                <h2 className="text-xl font-extrabold tracking-tight text-white">
                  CIVIC<span className="text-blue-400">SIGNAL</span>
                </h2>
                <p className="text-[9px] font-semibold tracking-[1.5px] text-slate-400">
                  SMARTER CITIES. BETTER LIVING.
                </p>
              </div>
            </Link>

            <p className="mt-5 max-w-sm text-sm leading-7 text-slate-400">
              Empowering citizens to report civic problems and helping
              communities turn everyday concerns into real-world solutions.
            </p>
          </div>

          {/* Quick Links */}
          <div>
            <h3 className="mb-5 text-sm font-bold uppercase tracking-wider text-white">
              Quick Links
            </h3>

            <ul className="space-y-3 text-sm">
              <li>
                <Link
                  to="/"
                  className="transition hover:text-blue-400"
                >
                  Home
                </Link>
              </li>

              <li>
                <Link
                  to="/login"
                  className="transition hover:text-blue-400"
                >
                  Login
                </Link>
              </li>

              <li>
                <Link
                  to="/register"
                  className="transition hover:text-blue-400"
                >
                  Create Account
                </Link>
              </li>
            </ul>
          </div>

          {/* Platform Information */}
          <div>
            <h3 className="mb-5 text-sm font-bold uppercase tracking-wider text-white">
              Our Platform
            </h3>

            <div className="space-y-4">
              <div className="flex items-start gap-3">
                <ShieldCheck
                  size={19}
                  className="mt-0.5 shrink-0 text-blue-400"
                />
                <div>
                  <p className="text-sm font-semibold text-slate-200">
                    Account Security
                  </p>
                  <p className="mt-1 text-xs leading-5 text-slate-400">
                    Secure role-based access for platform users.
                  </p>
                </div>
              </div>

              <div className="flex items-start gap-3">
                <MapPin
                  size={19}
                  className="mt-0.5 shrink-0 text-blue-400"
                />
                <div>
                  <p className="text-sm font-semibold text-slate-200">
                    Location-Based Reporting
                  </p>
                  <p className="mt-1 text-xs leading-5 text-slate-400">
                    Report and track civic issues by location.
                  </p>
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Bottom Bar */}
        <div className="mt-12 flex flex-col gap-4 border-t border-slate-800 pt-6 sm:flex-row sm:items-center sm:justify-between">
          <p className="text-xs text-slate-400">
            © {new Date().getFullYear()} CIVICSIGNAL. All rights reserved.
          </p>

          <p className="flex items-center gap-2 text-xs text-slate-400">
            Built for better communities
            <ArrowUpRight size={14} className="text-blue-400" />
          </p>
        </div>

      </div>
    </footer>
  );
}

export default Footer;
