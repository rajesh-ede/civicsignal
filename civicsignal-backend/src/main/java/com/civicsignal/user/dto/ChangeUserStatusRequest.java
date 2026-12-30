package com.civicsignal.user.dto;

import com.civicsignal.common.enums.AccountStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Administrative request payload to change a user's account lifecycle status.
 */
public record ChangeUserStatusRequest(
        @NotNull(message = "Account status must not be null")
        AccountStatus status
) {
}
