
import { Link } from "react-router-dom";
import {
  ArrowRight,
  MapPin,
  ShieldCheck,
  Users,
  Camera,
  BrainCircuit,
  ClipboardCheck,
  BellRing,
  SearchCheck,
  Building2,
  CheckCircle2,
  FilePlus2,
  Route,
  MessageSquareText,
} from "lucide-react";

const features = [
  {
    icon: Camera,
    title: "Simple Issue Reporting",
    description:
      "Report potholes, garbage, water leaks and other civic problems with descriptions and photos.",
  },
  {
    icon: MapPin,
    title: "Location-Based Reports",
    description:
      "Identify where an issue occurs using location details and an interactive map.",
  },
  {
    icon: BrainCircuit,
    title: "Smart Duplicate Detection",
    description:
      "Help identify similar reports so departments can coordinate their response efficiently.",
  },
  {
    icon: SearchCheck,
    title: "Intelligent Prioritization",
    description:
      "Support better attention to civic issues through priority assessment.",
  },
  {
    icon: Building2,
    title: "Department Coordination",
    description:
      "Connect reported issues with the relevant departments and field workers.",
  },
  {
    icon: BellRing,
    title: "Real-Time Notifications",
    description:
      "Stay informed as reports move through assignment, review and resolution.",
  },
];

const steps = [
  {
    number: "01",
    icon: FilePlus2,
    title: "Report an Issue",
    description:
      "Submit a civic complaint with a description, category, photo and location.",
  },
  {
    number: "02",
    icon: SearchCheck,
    title: "Review and Assign",
    description:
      "The relevant department reviews the report and coordinates the response.",
  },
  {
    number: "03",
    icon: Route,
    title: "Take Action",
    description:
      "An assigned field worker investigates the problem and carries out the work.",
  },
  {
    number: "04",
    icon: ClipboardCheck,
    title: "Verify Resolution",
    description:
      "The department reviews the submitted resolution and updates the issue status.",
  },
];

function HomePage() {
  return (
    <div className="overflow-hidden bg-white">

      {/* HERO SECTION */}
      <section className="relative bg-[#f5f8fc]">
        <div className="mx-auto grid max-w-7xl items-center gap-12 px-5 py-16 sm:px-6 sm:py-20 lg:grid-cols-2 lg:gap-16 lg:px-8 lg:py-24">

          <div className="max-w-2xl">
            <div className="mb-6 inline-flex items-center gap-2 rounded-full border border-blue-200 bg-white px-4 py-2 text-xs font-bold tracking-wide text-blue-700">
              <span className="h-2 w-2 rounded-full bg-green-500" />
              BUILDING BETTER COMMUNITIES TOGETHER
            </div>

            <h1 className="text-4xl font-extrabold leading-[1.15] tracking-tight text-slate-900 sm:text-5xl lg:text-6xl">
              Your City.
              <br />
              Your Voice.
              <br />
              <span className="text-blue-700">Real Solutions.</span>
            </h1>

            <p className="mt-6 max-w-xl text-base leading-8 text-slate-600 sm:text-lg">
              A smarter way to report civic problems, connect with local
              departments and follow issues from the first report to
              real-world resolution.
            </p>

            <div className="mt-8 flex flex-col gap-3 sm:flex-row">



<Link
  to="/register"
  style={{
    backgroundColor: "#1e40af",
    color: "#ffffff",
    padding: "14px 24px",
    borderRadius: "8px",
    fontSize: "14px",
    fontWeight: "600",
    display: "inline-flex",
    alignItems: "center",
    justifyContent: "center",
    gap: "8px",
    textDecoration: "none",
    cursor: "pointer"
  }}
>
  Report a Civic Issue
  <ArrowRight size={18} color="#ffffff" />
</Link>
              <Link
                to="/login"
                className="inline-flex items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-6 py-3.5 text-sm font-bold text-slate-700 transition hover:border-blue-300 hover:bg-blue-50 hover:text-blue-700"
              >
                Sign In to Your Account
              </Link>
            </div>
            <div className="mt-10 flex flex-wrap gap-x-7 gap-y-4 border-t border-slate-200 pt-6">
              <div className="flex items-center gap-2 text-sm text-slate-600">
                <ShieldCheck size={19} className="text-green-700" />
                Secure access
              </div>
              <div className="flex items-center gap-2 text-sm text-slate-600">
                <MapPin size={19} className="text-blue-700" />
                Location-based reporting
              </div>
              <div className="flex items-center gap-2 text-sm text-slate-600">
                <Users size={19} className="text-blue-700" />
                Community-focused
              </div>
            </div>
          </div>

          {/* Hero Visual */}
          <div className="relative mx-auto w-full max-w-xl">
            <div className="absolute -right-5 -top-5 h-32 w-32 rounded-full bg-blue-100" />
            <div className="absolute -bottom-6 -left-5 h-36 w-36 rounded-full bg-emerald-100" />

            <div className="relative rounded-2xl border border-slate-200 bg-white p-5 shadow-xl sm:p-7">
              <div className="flex items-center justify-between border-b border-slate-100 pb-5">
                <div>
                  <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                    CIVICSIGNAL
                  </p>
                  <h2 className="mt-1 text-lg font-bold text-slate-900">
                    From report to resolution
                  </h2>
                </div>
                <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-blue-50 text-blue-700">
                  <Building2 size={24} />
                </div>
              </div>
              <div className="mt-6 space-y-4">
                <div className="rounded-xl border border-blue-100 bg-blue-50/70 p-4">
                  <div className="flex items-start gap-3">
                    <div className="rounded-lg bg-blue-100 p-2 text-blue-700">
                      <MessageSquareText size={20} />
                    </div>
                    <div>
                      <p className="text-sm font-bold text-slate-900">
                        Citizen reports a problem
                      </p>
                      <p className="mt-1 text-xs text-slate-600">
                        Issue details and location submitted.
                      </p>
                    </div>
                    <CheckCircle2
                      size={19}
                      className="ml-auto shrink-0 text-green-600"
                    />
                  </div>
                </div>
                <div className="ml-5 h-5 border-l-2 border-dashed border-slate-300" />
                <div className="rounded-xl border border-slate-200 p-4">
                  <div className="flex items-start gap-3">
                    <div className="rounded-lg bg-amber-50 p-2 text-amber-700">
                      <Building2 size={20} />
                    </div>
                    <div>
                      <p className="text-sm font-bold text-slate-900">
                        Department coordinates action
                      </p>
                      <p className="mt-1 text-xs text-slate-600">
                        Review, assignment and follow-up.
                      </p>
                    </div>
                  </div>
                </div>
                <div className="ml-5 h-5 border-l-2 border-dashed border-slate-300" />
                <div className="rounded-xl border border-green-200 bg-green-50 p-4">
                  <div className="flex items-start gap-3">
                    <div className="rounded-lg bg-green-100 p-2 text-green-700">
                      <ClipboardCheck size={20} />
                    </div>
                    <div>
                      <p className="text-sm font-bold text-slate-900">
                        Resolution verified
                      </p>
                      <p className="mt-1 text-xs text-slate-600">
                        A completed response to a civic issue.
                      </p>
                    </div>
                    <CheckCircle2
                      size={19}
                      className="ml-auto shrink-0 text-green-600"
                    />
                  </div>
                </div>
              </div>
              <div className="mt-6 flex items-center gap-3 rounded-lg bg-slate-900 px-4 py-3 text-white">
                <ShieldCheck size={21} className="shrink-0 text-green-400" />
                <p className="text-xs font-medium leading-5">
                  Transparent coordination. Accountable civic action.
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>
      {/* FEATURES SECTION */}
      <section id="features" className="scroll-mt-24 py-16 sm:py-20">
        <div className="mx-auto max-w-7xl px-5 sm:px-6 lg:px-8">
          <div className="mx-auto mb-12 max-w-2xl text-center">
            <p className="text-xs font-bold uppercase tracking-[2px] text-blue-700">
              PLATFORM CAPABILITIES
            </p>
            <h2 className="mt-3 text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl">
              Everything needed for smarter civic management
            </h2>
            <p className="mt-4 text-sm leading-7 text-slate-600 sm:text-base">
              From reporting local problems to coordinating their resolution,
              CIVICSIGNAL brings the important steps together in one platform.
            </p>
          </div>
          <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {features.map((feature) => {
              const Icon = feature.icon;
              return (
                <article
                  key={feature.title}
                  className="group rounded-xl border border-slate-200 bg-white p-6 transition duration-200 hover:-translate-y-1 hover:border-blue-200 hover:shadow-lg"
                >
                  <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-blue-50 text-blue-700 transition group-hover:bg-blue-700 group-hover:text-white">
                    <Icon size={23} />
                  </div>
                  <h3 className="mt-5 text-lg font-bold text-slate-900">
                    {feature.title}
                  </h3>
                  <p className="mt-3 text-sm leading-7 text-slate-600">
                    {feature.description}
                  </p>
                </article>
              );
            })}
          </div>
        </div>
      </section>
      {/* HOW IT WORKS */}
      <section id="how-it-works" className="scroll-mt-24 bg-[#f5f8fc] py-16 sm:py-20">
        <div className="mx-auto max-w-7xl px-5 sm:px-6 lg:px-8">
          <div className="mx-auto mb-12 max-w-2xl text-center">
            <p className="text-xs font-bold uppercase tracking-[2px] text-blue-700">
              HOW IT WORKS
            </p>
            <h2 className="mt-3 text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl">
              A clear path from problem to solution
            </h2>
            <p className="mt-4 text-sm leading-7 text-slate-600 sm:text-base">
              Every report follows a coordinated workflow designed to bring
              the right people together.
            </p>
          </div>
          <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
            {steps.map((step) => {
              const Icon = step.icon;
              return (
                <article
                  key={step.number}
                  className="relative rounded-xl border border-slate-200 bg-white p-6"
                >
                  <div className="flex items-center justify-between">
                    <span className="text-3xl font-extrabold text-blue-100">
                      {step.number}
                    </span>
                    <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-blue-50 text-blue-700">
                      <Icon size={22} />
                    </div>
                  </div>
                  <h3 className="mt-6 text-lg font-bold text-slate-900">
                    {step.title}
                  </h3>
                  <p className="mt-3 text-sm leading-7 text-slate-600">
                    {step.description}
                  </p>
                </article>
              );
            })}
          </div>
        </div>
      </section>
      {/* CALL TO ACTION */}
      <section className="bg-slate-900 py-16 sm:py-20">
        <div className="mx-auto max-w-4xl px-5 text-center sm:px-6">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-blue-600 text-white">
            <Building2 size={28} />
          </div>
          <h2 className="mt-6 text-3xl font-extrabold leading-tight text-white sm:text-4xl">
            Better communities start with your voice.
          </h2>
          <p className="mx-auto mt-5 max-w-2xl text-sm leading-7 text-slate-300 sm:text-base">
            See a civic problem in your neighbourhood? Report it through
            CIVICSIGNAL and help bring attention to the issues that matter.
          </p>
          <Link
            to="/register"
            className="mt-8 inline-flex items-center justify-center gap-2 rounded-lg bg-white px-6 py-3.5 text-sm font-bold text-blue-800 transition hover:bg-blue-50"
          >
            Get Started Today
            <ArrowRight size={18} />
          </Link>
        </div>
      </section>
    </div>
  );
}

export default HomePage;
