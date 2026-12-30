
import { Link } from "react-router-dom";
import { ArrowLeft, Home, MapPinOff } from "lucide-react";

function NotFoundPage() {
  return (
    <div className="flex min-h-[75vh] items-center justify-center bg-slate-50 px-5 py-16">
      <div className="w-full max-w-xl text-center">

        <div className="mx-auto flex h-20 w-20 items-center justify-center rounded-2xl bg-blue-100 text-blue-700">
          <MapPinOff size={38} strokeWidth={1.8} />
        </div>

        <p className="mt-8 text-sm font-bold uppercase tracking-[0.25em] text-blue-700">
          CIVICSIGNAL
        </p>

        <h1 className="mt-3 text-7xl font-extrabold tracking-tight text-slate-900 sm:text-8xl">
          404
        </h1>

        <h2 className="mt-4 text-2xl font-bold text-slate-800">
          Page Not Found
        </h2>

        <p className="mx-auto mt-4 max-w-md text-base leading-7 text-slate-500">
          Sorry, we couldn't find the page you're looking for.
          It may have been moved, removed, or the address may be incorrect.
        </p>

        <div className="mt-9 flex flex-col justify-center gap-3 sm:flex-row">
          <Link
            to="/"
            className="inline-flex items-center justify-center gap-2 rounded-xl bg-blue-700 px-6 py-3 font-semibold text-white transition hover:bg-blue-800"
          >
            <Home size={18} />
            Back to Home
          </Link>

          <button
            type="button"
            onClick={() => window.history.back()}
            className="inline-flex items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-6 py-3 font-semibold text-slate-700 transition hover:bg-slate-100"
          >
            <ArrowLeft size={18} />
            Go Back
          </button>
        </div>

      </div>
    </div>
  );
}

export default NotFoundPage;
