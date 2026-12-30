
import { useEffect, useState } from "react";
import userService from "../../users/services/userService";

function MembershipForm({ departments, onAssign, loading }) {
  const [staffUsers, setStaffUsers] = useState([]);
  const [departmentId, setDepartmentId] = useState("");
  const [userId, setUserId] = useState("");
  const [primary, setPrimary] = useState(true);
  const [fetchingUsers, setFetchingUsers] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    const fetchStaffUsers = async () => {
      try {
        setFetchingUsers(true);
        setError("");

        const response = await userService.getUsers({
          page: 0,
          size: 100,
        });

        const users = response.content || [];

        const eligibleStaff = users.filter(
          (user) =>
            ["DEPARTMENT_OFFICER", "FIELD_WORKER"].includes(user.role) &&
            user.status === "ACTIVE"
        );

        setStaffUsers(eligibleStaff);
      } catch (err) {
        setError(
          err.response?.data?.message ||
            "Unable to load staff members."
        );
      } finally {
        setFetchingUsers(false);
      }
    };

    fetchStaffUsers();
  }, []);

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError("");

    if (!departmentId || !userId) {
      setError("Please select both a department and a staff member.");
      return;
    }

    try {
      await onAssign(departmentId, {
        userId,
        primary,
      });

      setUserId("");
      setPrimary(true);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to assign department membership."
      );
    }
  };

  return (
    <div className="bg-white rounded-xl shadow-md p-6">
      <h2 className="text-xl font-bold mb-4">
        Assign Department Membership
      </h2>

      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label className="block font-medium mb-2">
            Select Department
          </label>

          <select
            value={departmentId}
            onChange={(event) => setDepartmentId(event.target.value)}
            className="w-full border rounded-lg p-3"
            required
          >
            <option value="">Choose department</option>

            {departments.map((department) => (
              <option key={department.id} value={department.id}>
                {department.name} ({department.code})
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="block font-medium mb-2">
            Select Staff Member
          </label>

          <select
            value={userId}
            onChange={(event) => setUserId(event.target.value)}
            className="w-full border rounded-lg p-3"
            required
            disabled={fetchingUsers}
          >
            <option value="">
              {fetchingUsers
                ? "Loading staff members..."
                : "Choose staff member"}
            </option>

            {staffUsers.map((user) => (
              <option key={user.id} value={user.id}>
                {user.fullName} — {user.email} ({user.role})
              </option>
            ))}
          </select>
        </div>

        <label className="flex items-center gap-2">
          <input
            type="checkbox"
            checked={primary}
            onChange={(event) => setPrimary(event.target.checked)}
          />
          Set as primary department
        </label>

        {error && (
          <p className="text-red-600 text-sm">{error}</p>
        )}

        <button
          type="submit"
          disabled={loading || fetchingUsers}
          style={{
            backgroundColor: "#1e40af",
            color: "#ffffff",
            padding: "10px 20px",
            borderRadius: "8px",
            fontWeight: "600",
          }}
        >
          {loading ? "Assigning..." : "Assign Membership"}
        </button>
      </form>
    </div>
  );
}

export default MembershipForm;
