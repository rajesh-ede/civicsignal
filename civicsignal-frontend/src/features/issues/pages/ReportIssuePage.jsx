
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  ArrowLeft,
  MapPin,
  FileText,
  AlertCircle,
  LoaderCircle,
  Navigation,
  ImagePlus,
  X,
  CheckCircle,
  ClipboardList,
  Camera,
  LocateFixed,
  ShieldCheck,
} from "lucide-react";

import useCategories from "../hooks/useCategories";
import reportService from "../services/reportService";

function SectionHeader({ number, icon: Icon, title, description }) {
  return (
    <div className="mb-5 flex items-start gap-3">
      <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-blue-50 text-blue-700">
        <Icon size={19} />
      </div>

      <div>
        <div className="flex flex-wrap items-center gap-2">
          <span className="text-xs font-bold text-blue-700">
            STEP {number}
          </span>
          <h2 className="text-base font-bold text-slate-900 sm:text-lg">
            {title}
          </h2>
        </div>

        {description && (
          <p className="mt-1 text-sm leading-6 text-slate-500">
            {description}
          </p>
        )}
      </div>
    </div>
  );
}

function ReportIssuePage() {
  const { categories, isLoading, error } = useCategories();

  const [formData, setFormData] = useState({
    categoryId: "",
    description: "",
    latitude: "",
    longitude: "",
    locationDescription: "",
  });

  const [formError, setFormError] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [selectedFile, setSelectedFile] = useState(null);
  const [previewUrl, setPreviewUrl] = useState("");
  const [photoError, setPhotoError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [createdReportId, setCreatedReportId] = useState(null);

  const handleChange = (event) => {
    const { name, value } = event.target;

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }));

    setFormError("");
    setSuccessMessage("");
  };

  const handleGetLocation = () => {
    setFormError("");

    if (!navigator.geolocation) {
      setFormError("Geolocation is not supported by your browser.");
      return;
    }

    navigator.geolocation.getCurrentPosition(
      (position) => {
        setFormData((previous) => ({
          ...previous,
          latitude: position.coords.latitude.toFixed(7),
          longitude: position.coords.longitude.toFixed(7),
        }));
      },
      (error) => {
        let message = "Unable to retrieve your location.";

        if (error.code === error.PERMISSION_DENIED) {
          message =
            "Location permission denied. Please allow location access.";
        } else if (error.code === error.POSITION_UNAVAILABLE) {
          message = "Your current location is unavailable.";
        } else if (error.code === error.TIMEOUT) {
          message = "Location request timed out. Please try again.";
        }

        setFormError(message);
      },
      {
        enableHighAccuracy: true,
        timeout: 15000,
        maximumAge: 0,
      }
    );
  };

  useEffect(() => {
    if (!selectedFile) {
      setPreviewUrl("");
      return;
    }

    const imageUrl = URL.createObjectURL(selectedFile);
    setPreviewUrl(imageUrl);

    return () => {
      URL.revokeObjectURL(imageUrl);
    };
  }, [selectedFile]);

  const handlePhotoChange = (event) => {
    const file = event.target.files?.[0];

    setPhotoError("");

    if (!file) return;

    if (!file.type.startsWith("image/")) {
      setPhotoError("Please select a valid image file.");
      event.target.value = "";
      return;
    }

    setSelectedFile(file);
    setSuccessMessage("");
  };

  const handleRemovePhoto = () => {
    setSelectedFile(null);
    setPreviewUrl("");
    setPhotoError("");

    const input = document.getElementById("issuePhoto");

    if (input) {
      input.value = "";
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    setFormError("");
    setSuccessMessage("");

    if (isLoading || isSubmitting) return;

    if (!createdReportId && !formData.categoryId) {
      setFormError("Please select an issue category.");
      return;
    }

    if (!createdReportId && formData.description.trim().length < 5) {
      setFormError("Description must contain at least 5 characters.");
      return;
    }

    const latitude = Number(formData.latitude);
    const longitude = Number(formData.longitude);

    if (
      !createdReportId &&
      (
        formData.latitude.trim() === "" ||
        formData.longitude.trim() === "" ||
        !Number.isFinite(latitude) ||
        !Number.isFinite(longitude) ||
        latitude < -90 ||
        latitude > 90 ||
        longitude < -180 ||
        longitude > 180
      )
    ) {
      setFormError(
        "Please enter valid latitude and longitude coordinates."
      );
      return;
    }

    setIsSubmitting(true);

    try {
      let reportId = createdReportId;

      if (!reportId) {
        const reportData = {
          categoryId: formData.categoryId,
          description: formData.description.trim(),
          latitude,
          longitude,
          locationDescription: formData.locationDescription.trim(),
        };

        const createdReport =
          await reportService.createReport(reportData);

        reportId = createdReport.id;

        if (!reportId) {
          throw new Error(
            "The report was created, but its ID was not returned."
          );
        }

        setCreatedReportId(reportId);
      }

      if (selectedFile) {
        await reportService.uploadAttachment(reportId, selectedFile);
      }

      setSuccessMessage(
        "Your civic issue report has been submitted successfully!"
      );

      setCreatedReportId(null);
      setSelectedFile(null);
      setPreviewUrl("");
      setPhotoError("");

      setFormData({
        categoryId: "",
        description: "",
        latitude: "",
        longitude: "",
        locationDescription: "",
      });

      const input = document.getElementById("issuePhoto");

      if (input) {
        input.value = "";
      }
    } catch (err) {
      console.error("Report submission error:", err);

      const message =
        err.response?.data?.message ||
        err.message ||
        "Unable to submit your report. Please try again.";

      if (createdReportId) {
        setFormError(
          `Your report was already created, but the photograph upload failed. ${message} You can try submitting again to retry the photograph upload without creating another report.`
        );
      } else if (createdReportId === null) {
        setFormError(message);
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  const isRetryingPhoto = Boolean(createdReportId);

  return (
    <main className="min-h-screen bg-[#f7f8fa] px-4 py-7 sm:px-6 sm:py-10 lg:px-8">
      <div className="mx-auto max-w-4xl">

        <Link
          to="/citizen/dashboard"
          className="mb-6 inline-flex items-center gap-2 text-sm font-semibold text-slate-600 transition hover:text-blue-700"
        >
          <ArrowLeft size={17} />
          Back to Dashboard
        </Link>

        {/* Page Introduction */}
        <div className="mb-7">
          <div className="mb-3 inline-flex items-center gap-2 rounded-full border border-blue-100 bg-blue-50 px-3 py-1.5 text-xs font-bold text-blue-700">
            <ShieldCheck size={15} />
            CIVICSIGNAL CITIZEN PORTAL
          </div>

          <h1 className="text-2xl font-bold tracking-tight text-slate-950 sm:text-3xl lg:text-4xl">
            Report a Civic Issue
          </h1>

          <p className="mt-3 max-w-2xl text-sm leading-7 text-slate-600 sm:text-base">
            Help make your neighbourhood better. Tell us about the problem,
            provide its location and attach a photograph if available.
          </p>
        </div>

        {/* Reporting Guidance */}
        <div className="mb-6 grid gap-3 sm:grid-cols-3">
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-4">
            <FileText size={20} className="shrink-0 text-blue-700" />
            <div>
              <p className="text-xs font-bold text-slate-800">Describe</p>
              <p className="text-xs text-slate-500">Explain the problem</p>
            </div>
          </div>

          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-4">
            <MapPin size={20} className="shrink-0 text-blue-700" />
            <div>
              <p className="text-xs font-bold text-slate-800">Locate</p>
              <p className="text-xs text-slate-500">Share its location</p>
            </div>
          </div>

          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-4">
            <Camera size={20} className="shrink-0 text-blue-700" />
            <div>
              <p className="text-xs font-bold text-slate-800">Attach</p>
              <p className="text-xs text-slate-500">Add a photograph</p>
            </div>
          </div>
        </div>

        {/* Main Form */}
        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">

          <div className="border-b border-slate-200 px-5 py-5 sm:px-8">
            <h2 className="text-lg font-bold text-slate-900">
              Issue Submission Form
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              Please provide accurate information to help the department
              investigate your report.
            </p>
          </div>

          <div className="p-5 sm:p-8">

            {error && (
              <div
                role="alert"
                className="mb-6 flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm leading-6 text-red-700"
              >
                <AlertCircle size={19} className="mt-0.5 shrink-0" />
                <p>{error}</p>
              </div>
            )}

            {successMessage && (
              <div
                role="status"
                className="mb-6 flex items-start gap-3 rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-sm leading-6 text-emerald-800"
              >
                <CheckCircle size={20} className="mt-0.5 shrink-0" />
                <div>
                  <p className="font-bold">Report submitted successfully</p>
                  <p className="mt-1">{successMessage}</p>
                  <Link
                    to="/citizen/my-reports"
                    className="mt-2 inline-block font-bold underline underline-offset-2"
                  >
                    View My Reports
                  </Link>
                </div>
              </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-8">

              {/* Step 1: Category */}
              <section>
                <SectionHeader
                  number="01"
                  icon={ClipboardList}
                  title="Issue Information"
                  description="Choose the category that best describes the civic problem."
                />

                <div className="pl-0 sm:pl-12">
                  <label
                    htmlFor="categoryId"
                    className="mb-2 block text-sm font-semibold text-slate-700"
                  >
                    Issue Category <span className="text-red-600">*</span>
                  </label>

                  <select
                    id="categoryId"
                    name="categoryId"
                    value={formData.categoryId}
                    onChange={handleChange}
                    disabled={
                      isLoading ||
                      isSubmitting ||
                      Boolean(createdReportId)
                    }
                    required
                    className="w-full rounded-xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-800 outline-none transition focus:border-blue-600 focus:ring-4 focus:ring-blue-50 disabled:bg-slate-100"
                  >
                    <option value="">
                      {isLoading
                        ? "Loading categories..."
                        : "Select an issue category"}
                    </option>

                    {categories.map((category) => (
                      <option key={category.id} value={category.id}>
                        {category.name}
                      </option>
                    ))}
                  </select>

                  <p className="mt-2 text-xs leading-5 text-slate-500">
                    Selecting the correct category helps route your report
                    to the appropriate civic department.
                  </p>
                </div>
              </section>

              <div className="border-t border-slate-100" />

              {/* Step 2: Description */}
              <section>
                <SectionHeader
                  number="02"
                  icon={FileText}
                  title="Describe the Problem"
                  description="Explain what happened and provide useful details."
                />

                <div className="pl-0 sm:pl-12">
                  <label
                    htmlFor="description"
                    className="mb-2 block text-sm font-semibold text-slate-700"
                  >
                    Issue Description <span className="text-red-600">*</span>
                  </label>

                  <textarea
                    id="description"
                    name="description"
                    value={formData.description}
                    onChange={handleChange}
                    minLength={5}
                    maxLength={4000}
                    rows={5}
                    required
                    disabled={isSubmitting || Boolean(createdReportId)}
                    placeholder="For example: There is a large pothole near the main road causing difficulties for vehicles and pedestrians..."
                    className="w-full resize-y rounded-xl border border-slate-300 px-4 py-3 text-sm leading-6 text-slate-800 outline-none transition placeholder:text-slate-400 focus:border-blue-600 focus:ring-4 focus:ring-blue-50 disabled:bg-slate-100"
                  />

                  <div className="mt-2 flex flex-wrap justify-between gap-2">
                    <p className="text-xs text-slate-500">
                      Minimum 5 characters. Maximum 4,000 characters.
                    </p>

                    <p className="text-xs font-medium tabular-nums text-slate-500">
                      {formData.description.length}/4000
                    </p>
                  </div>
                </div>
              </section>

              <div className="border-t border-slate-100" />

              {/* Step 3: Location */}
              <section>
                <SectionHeader
                  number="03"
                  icon={MapPin}
                  title="Issue Location"
                  description="Provide the location where the civic problem exists."
                />

                <div className="pl-0 sm:pl-12">

                  <div className="mb-5 rounded-xl border border-blue-100 bg-blue-50/60 p-4">
                    <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                      <div className="flex items-start gap-3">
                        <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-white text-blue-700">
                          <LocateFixed size={19} />
                        </div>

                        <div>
                          <p className="text-sm font-bold text-slate-800">
                            Use your current location
                          </p>
                          <p className="mt-1 text-xs leading-5 text-slate-500">
                            Allow location access to automatically fill
                            your GPS coordinates.
                          </p>
                        </div>
                      </div>

                      <button
                        type="button"
                        onClick={handleGetLocation}
                        disabled={
                          isSubmitting || Boolean(createdReportId)
                        }
                        className="inline-flex shrink-0 items-center justify-center gap-2 rounded-lg bg-blue-700 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-blue-800 disabled:opacity-50"
                      >
                        <Navigation size={16} />
                        Get Location
                      </button>
                    </div>
                  </div>

                  <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">

                    <div>
                      <label
                        htmlFor="latitude"
                        className="mb-2 block text-sm font-semibold text-slate-700"
                      >
                        Latitude <span className="text-red-600">*</span>
                      </label>

                      <input
                        id="latitude"
                        name="latitude"
                        type="number"
                        step="any"
                        min="-90"
                        max="90"
                        value={formData.latitude}
                        onChange={handleChange}
                        required
                        disabled={
                          isSubmitting || Boolean(createdReportId)
                        }
                        placeholder="e.g. 17.4948"
                        className="w-full rounded-xl border border-slate-300 px-4 py-3 text-sm outline-none transition focus:border-blue-600 focus:ring-4 focus:ring-blue-50 disabled:bg-slate-100"
                      />
                    </div>

                    <div>
                      <label
                        htmlFor="longitude"
                        className="mb-2 block text-sm font-semibold text-slate-700"
                      >
                        Longitude <span className="text-red-600">*</span>
                      </label>

                      <input
                        id="longitude"
                        name="longitude"
                        type="number"
                        step="any"
                        min="-180"
                        max="180"
                        value={formData.longitude}
                        onChange={handleChange}
                        required
                        disabled={
                          isSubmitting || Boolean(createdReportId)
                        }
                        placeholder="e.g. 78.3997"
                        className="w-full rounded-xl border border-slate-300 px-4 py-3 text-sm outline-none transition focus:border-blue-600 focus:ring-4 focus:ring-blue-50 disabled:bg-slate-100"
                      />
                    </div>
                  </div>

                  <div className="mt-5">
                    <label
                      htmlFor="locationDescription"
                      className="mb-2 block text-sm font-semibold text-slate-700"
                    >
                      Location Description
                      <span className="ml-2 text-xs font-normal text-slate-400">
                        Optional
                      </span>
                    </label>

                    <input
                      id="locationDescription"
                      name="locationDescription"
                      type="text"
                      maxLength={300}
                      value={formData.locationDescription}
                      onChange={handleChange}
                      disabled={
                        isSubmitting || Boolean(createdReportId)
                      }
                      placeholder="Street name, nearby landmark, area..."
                      className="w-full rounded-xl border border-slate-300 px-4 py-3 text-sm outline-none transition placeholder:text-slate-400 focus:border-blue-600 focus:ring-4 focus:ring-blue-50 disabled:bg-slate-100"
                    />
                  </div>

                  <p className="mt-3 text-xs leading-5 text-slate-500">
                    Make sure the coordinates identify the actual location
                    of the problem, not necessarily your current position.
                  </p>
                </div>
              </section>

              <div className="border-t border-slate-100" />

              {/* Step 4: Photograph */}
              <section>
                <SectionHeader
                  number="04"
                  icon={Camera}
                  title="Add a Photograph"
                  description="A photograph can help the department understand the issue. This step is optional."
                />

                <div className="pl-0 sm:pl-12">

                  <label
                    htmlFor="issuePhoto"
                    className="flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed border-slate-300 bg-slate-50 px-4 py-8 text-center transition hover:border-blue-400 hover:bg-blue-50/50"
                  >
                    <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-xl bg-white text-blue-700 shadow-sm">
                      <ImagePlus size={25} />
                    </div>

                    <span className="text-sm font-bold text-slate-800">
                      Choose a photograph
                    </span>

                    <span className="mt-2 text-xs text-slate-500">
                      Browse images on your device
                    </span>

                    <span className="mt-3 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-600">
                      Select Image
                    </span>

                    <input
                      id="issuePhoto"
                      type="file"
                      accept="image/*"
                      onChange={handlePhotoChange}
                      disabled={isSubmitting}
                      className="hidden"
                    />
                  </label>

                  {photoError && (
                    <p
                      role="alert"
                      className="mt-3 flex items-center gap-2 text-sm text-red-600"
                    >
                      <AlertCircle size={16} />
                      {photoError}
                    </p>
                  )}

                  {selectedFile && previewUrl && (
                    <div className="relative mt-4 overflow-hidden rounded-xl border border-slate-200 bg-white">
                      <img
                        src={previewUrl}
                        alt="Selected civic issue"
                        className="max-h-72 w-full bg-slate-100 object-contain"
                      />

                      <button
                        type="button"
                        onClick={handleRemovePhoto}
                        disabled={isSubmitting}
                        className="absolute right-3 top-3 inline-flex items-center gap-1.5 rounded-lg bg-red-600 px-3 py-2 text-xs font-bold text-white shadow-sm transition hover:bg-red-700 disabled:opacity-50"
                      >
                        <X size={15} />
                        Remove
                      </button>

                      <div className="flex items-center justify-between gap-3 border-t border-slate-100 px-4 py-3">
                        <div className="min-w-0">
                          <p className="truncate text-sm font-semibold text-slate-800">
                            {selectedFile.name}
                          </p>
                          <p className="mt-1 text-xs text-slate-500">
                            {(selectedFile.size / (1024 * 1024)).toFixed(2)} MB
                          </p>
                        </div>

                        <CheckCircle
                          size={19}
                          className="shrink-0 text-emerald-600"
                        />
                      </div>
                    </div>
                  )}
                </div>
              </section>

              {/* Submission Feedback */}
              {formError && (
                <div
                  role="alert"
                  className="flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm leading-6 text-red-700"
                >
                  <AlertCircle size={19} className="mt-0.5 shrink-0" />
                  <p>{formError}</p>
                </div>
              )}

              {/* Submit */}
              <div className="border-t border-slate-200 pt-6">
                <button
                  type="submit"
                  disabled={
                    isLoading ||
                    isSubmitting ||
                    categories.length === 0
                  }
                  className="flex w-full items-center justify-center gap-2 rounded-xl bg-blue-700 px-5 py-3.5 text-sm font-bold text-white shadow-sm transition hover:bg-blue-800 focus:outline-none focus:ring-4 focus:ring-blue-100 disabled:cursor-not-allowed disabled:opacity-60"
                >
                  {isSubmitting ? (
                    <>
                      <LoaderCircle size={19} className="animate-spin" />
                      Submitting Report...
                    </>
                  ) : isRetryingPhoto ? (
                    <>
                      <ImagePlus size={18} />
                      Retry Photograph Upload
                    </>
                  ) : (
                    <>
                      <CheckCircle size={18} />
                      Submit Civic Issue Report
                    </>
                  )}
                </button>

                <p className="mt-3 text-center text-xs leading-5 text-slate-500">
                  Fields marked with <span className="font-bold text-red-600">*</span> are required.
                  Please review your information before submitting.
                </p>
              </div>

            </form>
          </div>
        </div>

        <p className="mt-5 text-center text-xs leading-5 text-slate-500">
          Your report helps make public spaces safer and better for everyone.
        </p>
      </div>
    </main>
  );
}

export default ReportIssuePage;
