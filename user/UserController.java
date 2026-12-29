package com.tms.demo.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.tms.demo.user.dto.UserProfileUpdateRequest;
import com.tms.demo.user.dto.UserResponse;
import com.tms.demo.user.dto.UserRoleUpdateRequest;
import com.tms.demo.user.dto.UserStatusUpdateRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public UserResponse getMyProfile(Authentication authentication) {

        Long userId = (Long) authentication.getPrincipal();

        return userService.getUserProfile(userId);
    }
    @PutMapping("/me")
    public UserResponse updateMyProfile(
            Authentication authentication,
            @jakarta.validation.Valid @RequestBody UserProfileUpdateRequest request) {

        Long userId = (Long) authentication.getPrincipal();

        return userService.updateMyProfile(userId, request);
    }

@GetMapping
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public Page<UserResponse> getAllUsers(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String role,
        @RequestParam(required = false) Boolean active,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size) {

    if (page < 0 || size < 1 || size > 100) {
        throw new IllegalArgumentException(
                "Invalid pagination parameters");
    }

    Pageable pageable = PageRequest.of(page, size);

    return userService.getAllUsers(
            search, role, active, pageable);
}

    @GetMapping("/{userId}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public UserResponse getUserById(@PathVariable Long userId) {

        return userService.getUserById(userId);
    }
    @PatchMapping("/{userId}/status")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public UserResponse updateUserStatus(
            Authentication authentication,
            @PathVariable Long userId,
            @RequestBody UserStatusUpdateRequest request) {

        Long adminId = (Long) authentication.getPrincipal();

        return userService.updateUserStatus(
                adminId,
                userId,
                request.active()
        );
    }
    @PutMapping("/{userId}/roles")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public UserResponse updateUserRoles(
            Authentication authentication,
            @PathVariable Long userId,
            @Valid @RequestBody UserRoleUpdateRequest request) {

        Long adminId = (Long) authentication.getPrincipal();

        return userService.updateUserRoles(
                adminId,
                userId,
                request.roles()
        );
    }
}