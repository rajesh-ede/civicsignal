import { Link } from "react-router-dom";
import { ArrowRight, MapPin, ShieldCheck, Users } from "lucide-react";

function HeroSection() {
  return (
    <section className="relative overflow-hidden bg-slate-50">
      <div className="mx-auto grid max-w-7xl items-center gap-12 px-5 py-20 lg:grid-cols-2 lg:px-8 lg:py-28">
        <div>
          <span className="inline-flex items-center gap-2 rounded-full bg-blue-100 px-4 py-2 text-sm font-semibold text-blue-700">
            <MapPin size={16} />
            Building Better Communities
          </span>

          <h1 className="mt-7 text-4xl font-extrabold leading-tight tracking-tight text-slate-950 sm:text-6xl">
            Your City.
            <br />
            Your Voice.
            <span className="block text-blue-700">Real Solutions.</span>
          </h1>

          <p className="mt-6 max-w-xl text-lg leading-8 text-slate-600">
            Report civic issues, track their progress, and help local
            authorities build cleaner, safer, and smarter communities.
          </p>

          <div className="mt-9 flex flex-col gap-4 sm:flex-row">
            <Link
              to="/register"
              className="inline-flex items-center justify-center gap-2 rounded-xl bg-blue-700 px-7 py-4 font-bold text-white transition hover:bg-blue-800"
            >
              Report an Issue
              <ArrowRight size={19} />
            </Link>

            <Link
              to="/login"
              className="rounded-xl border border-slate-300 bg-white px-7 py-4 text-center font-bold text-slate-700 transition hover:bg-slate-100"
            >
              Track Your Reports
            </Link>
          </div>

          <div className="mt-12 flex flex-wrap gap-7">
            <div className="flex items-center gap-2 text-sm text-slate-600">
              <ShieldCheck className="text-blue-700" size={20} />
              Transparent Resolution
            </div>
            <div className="flex items-center gap-2 text-sm text-slate-600">
              <Users className="text-blue-700" size={20} />
              Citizen Powered
            </div>
          </div>
        </div>

        <div className="relative">
          <div className="rounded-3xl border border-slate-200 bg-white p-5 shadow-xl sm:p-8">
            <div className="flex items-center justify-between">
              <div>
                <p className="text-sm font-semibold text-slate-500">
                  CIVICSIGNAL
                </p>
                <h2 className="mt-1 text-xl font-bold text-slate-900">
                  Community Overview
                </h2>
              </div>
              <span className="rounded-full bg-green-100 px-3 py-1 text-xs font-bold text-green-700">
                Live Platform
              </span>
            </div>

            <div className="mt-7 grid grid-cols-2 gap-4">
              <div className="rounded-2xl bg-blue-50 p-5">
                <p className="text-sm text-slate-600">Issues Reported</p>
                <p className="mt-2 text-3xl font-extrabold text-blue-700">
                  1,250+
                </p>
              </div>

              <div className="rounded-2xl bg-green-50 p-5">
                <p className="text-sm text-slate-600">Issues Resolved</p>
                <p className="mt-2 text-3xl font-extrabold text-green-700">
                  980+
                </p>
              </div>
            </div>

            <div className="mt-5 rounded-2xl bg-slate-50 p-5">
              <div className="flex items-center justify-between">
                <p className="font-bold text-slate-800">Resolution Progress</p>
                <p className="font-bold text-blue-700">78%</p>
              </div>
              <div className="mt-4 h-3 overflow-hidden rounded-full bg-slate-200">
                <div className="h-full w-[78%] rounded-full bg-blue-700" />
              </div>
              <p className="mt-3 text-sm text-slate-500">
                Illustrative platform statistics
              </p>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}

export default HeroSection;