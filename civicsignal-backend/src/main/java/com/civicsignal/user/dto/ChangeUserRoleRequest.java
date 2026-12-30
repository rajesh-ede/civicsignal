package com.civicsignal.user.dto;

import com.civicsignal.common.enums.UserRole;
import jakarta.validation.constraints.NotNull;

/**
 * Administrative request payload to change a user's platform role.
 */
public record ChangeUserRoleRequest(
        @NotNull(message = "Role must not be null")
        UserRole role
) {
}
