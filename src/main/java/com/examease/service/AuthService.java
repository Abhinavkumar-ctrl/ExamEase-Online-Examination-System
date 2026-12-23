package com.examease.service;

import com.examease.dto.AuthDtos.*;
import com.examease.entity.Role;
import com.examease.entity.RoleName;
import com.examease.entity.User;
import com.examease.exception.BadRequestException;
import com.examease.exception.ConflictException;
import com.examease.exception.ResourceNotFoundException;
import com.examease.repository.RoleRepository;
import com.examease.repository.UserRepository;
import com.examease.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       SecurityContextRepository securityContextRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @Transactional
    public UserDto register(RegisterRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        RoleName roleName = resolveAllowedRegistrationRole(req.role());
        Role role = roleRepository.findByName(roleName)
            .orElseThrow(() -> new ResourceNotFoundException("Configured role not found: " + roleName));

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setActive(true);
        user.setRoles(Set.of(role));

        User saved = userRepository.save(user);
        return toUserDto(saved);
    }

    public UserDto login(LoginRequest req, HttpServletRequest request, HttpServletResponse response) {
        String normalizedEmail = req.email().trim().toLowerCase();
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(normalizedEmail, req.password())
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        CustomUserDetails cud = (CustomUserDetails) authentication.getPrincipal();
        return userRepository.findById(cud.getId())
            .map(this::toUserDto)
            .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    public void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    @Transactional(readOnly = true)
    public UserDto getCurrentUserProfile(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return toUserDto(user);
    }

    @Transactional
    public UserDto updateProfile(Long userId, UpdateProfileRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        user.setFullName(req.fullName().trim());
        User saved = userRepository.save(user);
        return toUserDto(saved);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
    }

    private RoleName resolveAllowedRegistrationRole(String requestedRole) {
        if (requestedRole == null || requestedRole.isBlank()) {
            return RoleName.ROLE_STUDENT;
        }
        String r = requestedRole.trim().toUpperCase();
        if ("STUDENT".equals(r) || "ROLE_STUDENT".equals(r)) {
            return RoleName.ROLE_STUDENT;
        }
        if ("TEACHER".equals(r) || "ROLE_TEACHER".equals(r)) {
            return RoleName.ROLE_TEACHER;
        }
        // Admin accounts cannot be self-registered for security
        throw new BadRequestException("Self-registration is allowed only for STUDENT or TEACHER roles.");
    }

    public UserDto toUserDto(User u) {
        List<String> roles = u.getRoles().stream()
            .map(role -> role.getName().name())
            .sorted()
            .toList();
        return new UserDto(u.getId(), u.getFullName(), u.getEmail(), u.isActive(), roles, u.getCreatedAt());
    }
}
