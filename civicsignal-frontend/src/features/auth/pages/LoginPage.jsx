
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  Building2,
  LockKeyhole,
  Mail,
  ArrowRight,
  ShieldCheck,
  CheckCircle2,
  Eye,
  EyeOff,
} from "lucide-react";

import useAuth from "../../../hooks/useAuth";

function LoginPage() {
  const navigate = useNavigate();
  const { login } = useAuth();

  const [formData, setFormData] = useState({
    email: "",
    password: "",
  });

  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [showPassword, setShowPassword] = useState(false);

  const handleChange = (event) => {
    const { name, value } = event.target;

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError("");
    setIsSubmitting(true);

    try {
      await login(formData);
      navigate("/", { replace: true });
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Login failed. Please check your credentials."
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <main className="min-h-[calc(100vh-80px)] bg-slate-50 px-3 py-4 sm:px-5 lg:px-6">
      <div className="mx-auto grid w-full max-w-5xl overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm lg:grid-cols-2">

        {/* Branding Panel */}
        <section className="relative hidden flex-col justify-between overflow-hidden bg-slate-900 p-7 text-white lg:flex xl:p-8">
          <div className="relative z-10">
            <div className="flex items-center gap-3">
              <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-blue-600">
                <Building2 size={21} />
              </div>

              <div>
                <h2 className="text-lg font-bold tracking-wide">
                  CIVICSIGNAL
                </h2>
                <p className="text-[11px] text-slate-400">
                  Smart Civic Intelligence Platform
                </p>
              </div>
            </div>

            <div className="mt-10">
              <p className="text-xs font-semibold uppercase tracking-widest text-blue-400">
                Building Better Communities
              </p>

              <h1 className="mt-3 text-3xl font-bold leading-tight xl:text-4xl">
                Your City.
                <br />
                Your Voice.
                <br />
                <span className="text-blue-400">
                  Our Responsibility.
                </span>
              </h1>

              <p className="mt-4 max-w-sm text-sm leading-6 text-slate-300">
                Report civic problems, track their progress and
                contribute towards building cleaner, safer and
                better-connected communities.
              </p>
            </div>

            <div className="mt-7 space-y-3">
              <div className="flex items-center gap-3">
                <CheckCircle2 size={17} className="text-emerald-400" />
                <span className="text-xs text-slate-200">
                  Transparent civic issue tracking
                </span>
              </div>

              <div className="flex items-center gap-3">
                <CheckCircle2 size={17} className="text-emerald-400" />
                <span className="text-xs text-slate-200">
                  Location-based issue reporting
                </span>
              </div>

              <div className="flex items-center gap-3">
                <CheckCircle2 size={17} className="text-emerald-400" />
                <span className="text-xs text-slate-200">
                  Connected citizens and departments
                </span>
              </div>
            </div>
          </div>

          <div className="relative z-10 mt-7 border-t border-slate-700 pt-4">
            <p className="text-xs text-slate-400">
              From Citizen Reports to Real-World Resolution.
            </p>
          </div>

          <div className="pointer-events-none absolute -bottom-24 -right-24 h-64 w-64 rounded-full border border-blue-400/10" />
          <div className="pointer-events-none absolute -bottom-12 -right-12 h-44 w-44 rounded-full border border-blue-400/10" />
        </section>

        {/* Login Form */}
        <section className="flex items-center justify-center px-5 py-7 sm:px-8 lg:px-10">
          <div className="w-full max-w-sm">

            {/* Mobile Branding */}
            <div className="mb-6 flex items-center justify-center gap-2.5 lg:hidden">
              <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-blue-700 text-white">
                <Building2 size={20} />
              </div>

              <div>
                <h2 className="text-base font-bold tracking-wide text-slate-900">
                  CIVICSIGNAL
                </h2>
                <p className="text-[11px] text-slate-500">
                  Smart Civic Intelligence
                </p>
              </div>
            </div>

            <div className="mb-5">
              <div className="mb-3 flex h-9 w-9 items-center justify-center rounded-lg bg-blue-50 text-blue-700">
                <ShieldCheck size={20} />
              </div>

              <p className="text-xs font-semibold text-blue-700">
                Welcome Back
              </p>

              <h1 className="mt-1 text-2xl font-bold tracking-tight text-slate-900">
                Sign in to your account
              </h1>

              <p className="mt-2 text-xs leading-5 text-slate-500">
                Enter your credentials to access your CIVICSIGNAL dashboard.
              </p>
            </div>

            <form onSubmit={handleSubmit} className="space-y-3">

              {/* Email */}
              <div>
                <label
                  htmlFor="email"
                  className="mb-1.5 block text-xs font-semibold text-slate-700"
                >
                  Email Address
                </label>

                <div className="relative">
                  <Mail
                    size={16}
                    className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400"
                  />

                  <input
                    id="email"
                    name="email"
                    type="email"
                    value={formData.email}
                    onChange={handleChange}
                    placeholder="you@example.com"
                    autoComplete="email"
                    required
                    className="h-10 w-full rounded-lg border border-slate-300 bg-white pl-10 pr-3 text-xs text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-blue-600 focus:ring-2 focus:ring-blue-50"
                  />
                </div>
              </div>

              {/* Password */}
              <div>
                <label
                  htmlFor="password"
                  className="mb-1.5 block text-xs font-semibold text-slate-700"
                >
                  Password
                </label>

                <div className="relative">
                  <LockKeyhole
                    size={16}
                    className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400"
                  />

                  <input
                    id="password"
                    name="password"
                    type={showPassword ? "text" : "password"}
                    value={formData.password}
                    onChange={handleChange}
                    placeholder="Enter your password"
                    autoComplete="current-password"
                    required
                    className="h-10 w-full rounded-lg border border-slate-300 bg-white pl-10 pr-10 text-xs text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-blue-600 focus:ring-2 focus:ring-blue-50"
                  />

                  <button
                    type="button"
                    onClick={() => setShowPassword((previous) => !previous)}
                    aria-label={showPassword ? "Hide password" : "Show password"}
                    className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-700"
                  >
                    {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                  </button>
                </div>
              </div>

              {/* Error */}
              {error && (
                <div
                  role="alert"
                  className="rounded-lg border border-red-200 bg-red-50 p-2.5 text-xs text-red-700"
                >
                  {error}
                </div>
              )}

              {/* Submit */}
              <button
                type="submit"
                disabled={isSubmitting}
                className="flex h-10 w-full items-center justify-center gap-2 rounded-lg bg-blue-700 px-4 text-xs font-bold text-white transition hover:bg-blue-800 focus:outline-none focus:ring-2 focus:ring-blue-200 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {isSubmitting ? "Signing in..." : "Sign In"}
                {!isSubmitting && <ArrowRight size={16} />}
              </button>
            </form>

            {/* Registration Link */}
            <div className="mt-5 border-t border-slate-100 pt-4 text-center">
              <p className="text-xs text-slate-600">
                Don't have an account?{" "}
                <Link
                  to="/register"
                  className="font-bold text-blue-700 hover:text-blue-900 hover:underline"
                >
                  Create Account
                </Link>
              </p>
            </div>

            <div className="mt-3 flex items-center justify-center gap-2 text-[11px] text-slate-400">
              <LockKeyhole size={12} />
              Secure account authentication
            </div>
          </div>
        </section>
      </div>
    </main>
  );
}

export default LoginPage;
