
import { useEffect, useState } from "react";
import MembershipForm from "../components/MembershipForm";
import {
  getActiveDepartments,
  getDepartmentMemberships,
  assignDepartmentMembership,
  endDepartmentMembership,
  setPrimaryDepartmentMembership,
} from "../services/departmentService";

function DepartmentMembershipPage() {
  const [departments, setDepartments] = useState([]);
  const [memberships, setMemberships] = useState([]);
  const [selectedDepartment, setSelectedDepartment] = useState("");
  const [loading, setLoading] = useState(false);
  const [pageLoading, setPageLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    const loadDepartments = async () => {
      try {
        const response = await getActiveDepartments();
        const departmentList = response.content || [];

        setDepartments(departmentList);

        if (departmentList.length > 0) {
          setSelectedDepartment(departmentList[0].id);
        }
      } catch (err) {
        setError(
          err.response?.data?.message ||
            "Unable to load departments."
        );
      } finally {
        setPageLoading(false);
      }
    };

    loadDepartments();
  }, []);

  const loadMemberships = async (departmentId) => {
    if (!departmentId) {
      setMemberships([]);
      return;
    }

    try {
      setError("");

      const response = await getDepartmentMemberships(
        departmentId,
        true
      );

      setMemberships(response.content || []);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load department memberships."
      );
    }
  };

  useEffect(() => {
    if (selectedDepartment) {
      loadMemberships(selectedDepartment);
    }
  }, [selectedDepartment]);

  const handleAssign = async (departmentId, membershipData) => {
    setLoading(true);

    try {
      await assignDepartmentMembership(
        departmentId,
        membershipData
      );

      await loadMemberships(departmentId);
    } finally {
      setLoading(false);
    }
  };

  const handleEndMembership = async (membershipId) => {
    const confirmed = window.confirm(
      "Are you sure you want to end this department membership?"
    );

    if (!confirmed) return;

    try {
      await endDepartmentMembership(
        selectedDepartment,
        membershipId
      );

      await loadMemberships(selectedDepartment);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to end membership."
      );
    }
  };

  const handleSetPrimary = async (membershipId) => {
    try {
      await setPrimaryDepartmentMembership(
        selectedDepartment,
        membershipId
      );

      await loadMemberships(selectedDepartment);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to update primary department."
      );
    }
  };

  if (pageLoading) {
    return <div className="p-6">Loading departments...</div>;
  }

  return (
    <div className="p-4 md:p-6 space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-gray-800">
          Department Membership Management
        </h1>

        <p className="text-gray-600 mt-1">
          Assign officers and field workers to municipal departments.
        </p>
      </div>

      {error && (
        <div className="bg-red-100 text-red-700 p-3 rounded-lg">
          {error}
        </div>
      )}

      <MembershipForm
        departments={departments}
        onAssign={handleAssign}
        loading={loading}
      />

      <div className="bg-white rounded-xl shadow-md p-6">
        <h2 className="text-xl font-bold mb-4">
          Department Members
        </h2>

        <label className="block font-medium mb-2">
          Select Department
        </label>

        <select
          value={selectedDepartment}
          onChange={(event) =>
            setSelectedDepartment(event.target.value)
          }
          className="w-full md:w-1/2 border rounded-lg p-3 mb-5"
        >
          {departments.map((department) => (
            <option key={department.id} value={department.id}>
              {department.name} ({department.code})
            </option>
          ))}
        </select>

        {memberships.length === 0 ? (
          <p className="text-gray-500">
            No active memberships found for this department.
          </p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-gray-100">
                  <th className="p-3 border">Name</th>
                  <th className="p-3 border">Email</th>
                  <th className="p-3 border">Role</th>
                  <th className="p-3 border">Primary</th>
                  <th className="p-3 border">Actions</th>
                </tr>
              </thead>

              <tbody>
                {memberships.map((membership) => (
                  <tr key={membership.id}>
                    <td className="p-3 border">
                      {membership.userFullName}
                    </td>

                    <td className="p-3 border">
                      {membership.userEmail}
                    </td>

                    <td className="p-3 border">
                      {membership.userRole}
                    </td>

                    <td className="p-3 border">
                      {membership.primary ? "Yes" : "No"}
                    </td>

                    <td className="p-3 border">
                      <div className="flex flex-wrap gap-2">
                        {!membership.primary && (
                          <button
                            onClick={() =>
                              handleSetPrimary(membership.id)
                            }
                            style={{
                              backgroundColor: "#1d4ed8",
                              color: "white",
                              padding: "6px 10px",
                              borderRadius: "6px",
                            }}
                          >
                            Set Primary
                          </button>
                        )}

                        <button
                          onClick={() =>
                            handleEndMembership(membership.id)
                          }
                          style={{
                            backgroundColor: "#dc2626",
                            color: "white",
                            padding: "6px 10px",
                            borderRadius: "6px",
                          }}
                        >
                          End Membership
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

export default DepartmentMembershipPage;
