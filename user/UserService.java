
package com.tms.demo.user;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import com.tms.demo.audit.AuditLogService;
import com.tms.demo.role.Role;
import com.tms.demo.role.RoleRepository;
import com.tms.demo.user.dto.UserProfileUpdateRequest;
import com.tms.demo.user.dto.UserResponse;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditLogService auditLogService;

    // ==========================================
    // GOOGLE LOGIN / REGISTRATION
    // ==========================================

    @Transactional
    public User processGoogleUser(OidcUser oidcUser) {

        // 1. Verify Google's email
        Boolean emailVerified =
                oidcUser.getClaimAsBoolean("email_verified");

        if (!Boolean.TRUE.equals(emailVerified)) {
            throw new IllegalStateException(
                    "Google email is not verified");
        }

        String googleId = oidcUser.getSubject();
        String email = oidcUser.getEmail();

        if (googleId == null || email == null) {
            throw new IllegalStateException(
                    "Required Google account information is missing");
        }

        // 2. Check whether the Google account already exists
        User user = userRepository.findByGoogleId(googleId)
                .orElse(null);

        if (user != null) {

            if (!user.isActive()) {
                throw new IllegalStateException(
                        "This account is deactivated");
            }

            user.getRoles().size();

            return user;
        }

        // 3. Check whether this email already exists
        user = userRepository.findByEmail(email)
                .orElse(null);

        if (user != null) {

            if (!user.isActive()) {
                throw new IllegalStateException(
                        "This account is deactivated");
            }

            // Link the verified Google account
            user.setGoogleId(googleId);
            user.setName(oidcUser.getFullName());
            user.setProfilePicture(oidcUser.getPicture());

            user.getRoles().size();

            User linkedUser = userRepository.save(user);

            auditLogService.log(
                    linkedUser.getId(),
                    "USER_GOOGLE_ACCOUNT_LINKED",
                    "USER",
                    linkedUser.getId(),
                    "Google account linked to an existing user account",
                    null
            );

            return linkedUser;
        }

        // 4. Create a new user
        User newUser = new User();

        newUser.setGoogleId(googleId);
        newUser.setName(oidcUser.getFullName());
        newUser.setEmail(email);
        newUser.setProfilePicture(oidcUser.getPicture());
        newUser.setActive(true);

        // 5. Assign default CUSTOMER role
        Role customerRole = roleRepository
                .findByName("ROLE_CUSTOMER")
                .orElseThrow(() -> new IllegalStateException(
                        "ROLE_CUSTOMER not found in database"));

        newUser.setRoles(new HashSet<>());
        newUser.getRoles().add(customerRole);

        // 6. Save user
        User savedUser = userRepository.save(newUser);

        // 7. Audit registration
        auditLogService.log(
                savedUser.getId(),
                "USER_REGISTERED",
                "USER",
                savedUser.getId(),
                "New user registered through Google authentication",
                null
        );

        return savedUser;
    }

    // ==========================================
    // GET USER PROFILE
    // ==========================================

    @Transactional(readOnly = true)
    public UserResponse getUserProfile(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException(
                        "User not found"));

        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getProfilePicture(),
                user.isActive(),
                user.getRoles()
                        .stream()
                        .map(Role::getName)
                        .collect(Collectors.toSet()),
                user.getCreatedAt()
        );
    }

    // ==========================================
    // UPDATE OWN PROFILE
    // ==========================================

    @Transactional
    public UserResponse updateMyProfile(
            Long userId,
            UserProfileUpdateRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException(
                        "User not found"));

        if (!user.isActive()) {
            throw new IllegalStateException(
                    "This account is deactivated");
        }

        user.setName(request.name().trim());
        user.setProfilePicture(request.profilePicture());

        User updatedUser = userRepository.save(user);

        // Audit profile update
        auditLogService.log(
                userId,
                "USER_PROFILE_UPDATED",
                "USER",
                updatedUser.getId(),
                "User updated their profile information",
                null
        );

        return new UserResponse(
                updatedUser.getId(),
                updatedUser.getName(),
                updatedUser.getEmail(),
                updatedUser.getProfilePicture(),
                updatedUser.isActive(),
                updatedUser.getRoles()
                        .stream()
                        .map(Role::getName)
                        .collect(Collectors.toSet()),
                updatedUser.getCreatedAt()
        );
    }

    // ==========================================
    // GET ALL USERS WITH FILTERS AND PAGINATION
    // ==========================================

    @Transactional(readOnly = true)
    public Page<UserResponse> getAllUsers(
            String search,
            String role,
            Boolean active,
            Pageable pageable) {

        Set<String> allowedRoles = Set.of(
                "ROLE_CUSTOMER",
                "ROLE_AGENT",
                "ROLE_ADMIN"
        );

        if (role != null && !role.isBlank()
                && !allowedRoles.contains(role)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid role filter"
            );
        }

        Specification<User> specification = (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (search != null && !search.isBlank()) {

                String keyword =
                        "%" + search.trim().toLowerCase() + "%";

                predicates.add(cb.or(
                        cb.like(
                                cb.lower(root.get("name")),
                                keyword
                        ),
                        cb.like(
                                cb.lower(root.get("email")),
                                keyword
                        )
                ));
            }

            if (role != null && !role.isBlank()) {

                var rolesJoin = root.join("roles");

                predicates.add(
                        cb.equal(rolesJoin.get("name"), role)
                );

                query.distinct(true);
            }

            if (active != null) {

                predicates.add(
                        cb.equal(root.get("active"), active)
                );
            }

            return cb.and(
                    predicates.toArray(new Predicate[0])
            );
        };

        return userRepository.findAll(specification, pageable)
                .map(user -> new UserResponse(
                        user.getId(),
                        user.getName(),
                        user.getEmail(),
                        user.getProfilePicture(),
                        user.isActive(),
                        user.getRoles()
                                .stream()
                                .map(Role::getName)
                                .collect(Collectors.toSet()),
                        user.getCreatedAt()
                ));
    }

    // ==========================================
    // GET USER BY ID
    // ==========================================

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException(
                        "User not found"));

        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getProfilePicture(),
                user.isActive(),
                user.getRoles()
                        .stream()
                        .map(Role::getName)
                        .collect(Collectors.toSet()),
                user.getCreatedAt()
        );
    }

    // ==========================================
    // ADMIN: ACTIVATE / DEACTIVATE USER
    // ==========================================

    @Transactional
    public UserResponse updateUserStatus(
            Long adminId,
            Long userId,
            boolean active) {

        // Prevent admin from deactivating their own account
        if (adminId.equals(userId) && !active) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot deactivate your own account"
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        boolean previousStatus = user.isActive();

        user.setActive(active);

        User updatedUser = userRepository.save(user);

        // Audit only when the status actually changes
        if (previousStatus != active) {

            String action = active
                    ? "USER_ACTIVATED"
                    : "USER_DEACTIVATED";

            String description =
                    "User account status changed from "
                    + previousStatus
                    + " to "
                    + active;

            auditLogService.log(
                    adminId,
                    action,
                    "USER",
                    updatedUser.getId(),
                    description,
                    null
            );
        }

        return new UserResponse(
                updatedUser.getId(),
                updatedUser.getName(),
                updatedUser.getEmail(),
                updatedUser.getProfilePicture(),
                updatedUser.isActive(),
                updatedUser.getRoles()
                        .stream()
                        .map(Role::getName)
                        .collect(Collectors.toSet()),
                updatedUser.getCreatedAt()
        );
    }

    // ==========================================
    // ADMIN: UPDATE USER ROLES
    // ==========================================

    @Transactional
    public UserResponse updateUserRoles(
            Long adminId,
            Long userId,
            Set<String> requestedRoles) {

        // Prevent an admin from changing their own roles
        if (adminId.equals(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot change your own roles"
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        // Allow only predefined roles
        Set<String> allowedRoles = Set.of(
                "ROLE_CUSTOMER",
                "ROLE_AGENT",
                "ROLE_ADMIN"
        );

        if (requestedRoles == null || requestedRoles.isEmpty()
                || !allowedRoles.containsAll(requestedRoles)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid roles. Allowed roles: "
                            + allowedRoles
            );
        }

        // Capture existing roles before updating
        Set<String> previousRoles = user.getRoles()
                .stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        // Prevent removal of the last active administrator
        boolean currentlyAdmin = previousRoles.contains("ROLE_ADMIN");

        boolean requestedAdmin =
                requestedRoles.contains("ROLE_ADMIN");

        if (user.isActive() && currentlyAdmin && !requestedAdmin) {

            long activeAdminCount =
                    userRepository.countByRoles_NameAndActiveTrue(
                            "ROLE_ADMIN"
                    );

            if (activeAdminCount <= 1) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Cannot remove the last active administrator"
                );
            }
        }

        // Load requested roles from database
        Set<Role> roles = requestedRoles.stream()
                .map(roleName -> roleRepository.findByName(roleName)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Role not found: " + roleName
                        )))
                .collect(Collectors.toSet());

        user.setRoles(roles);

        User updatedUser = userRepository.save(user);

        // Capture roles after updating
        Set<String> newRoles = updatedUser.getRoles()
                .stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        // Audit only when roles actually change
        if (!previousRoles.equals(newRoles)) {

            String description =
                    "User roles changed from "
                    + new TreeSet<>(previousRoles)
                    + " to "
                    + new TreeSet<>(newRoles);

            auditLogService.log(
                    adminId,
                    "USER_ROLES_UPDATED",
                    "USER",
                    updatedUser.getId(),
                    description,
                    null
            );
        }

        return new UserResponse(
                updatedUser.getId(),
                updatedUser.getName(),
                updatedUser.getEmail(),
                updatedUser.getProfilePicture(),
                updatedUser.isActive(),
                newRoles,
                updatedUser.getCreatedAt()
        );
    }
}
