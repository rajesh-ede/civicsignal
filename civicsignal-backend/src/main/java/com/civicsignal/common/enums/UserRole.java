package com.civicsignal.common.enums;

/**
 * Confirmed platform roles for CIVICSIGNAL.
 */
public enum UserRole {
    CITIZEN,
    ADMIN,
    DEPARTMENT_OFFICER,
    FIELD_WORKER;

    /**
     * Returns true for roles that are eligible for department membership.
     */
    public boolean isDepartmentStaff() {
        return this == DEPARTMENT_OFFICER || this == FIELD_WORKER;
    }
}
