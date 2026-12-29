package com.tms.demo.user.dto;

import java.util.Set;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;

public record UserRoleUpdateRequest(

    @NotEmpty(message = "At least one role is required")
    Set<@NotBlank String> roles

) {
}