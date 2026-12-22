package com.examease;

import com.examease.dto.AuthDtos.LoginRequest;
import com.examease.dto.AuthDtos.RegisterRequest;
import com.examease.dto.AuthDtos.UserDto;
import com.examease.entity.Role;
import com.examease.entity.RoleName;
import com.examease.entity.User;
import com.examease.exception.BadRequestException;
import com.examease.exception.ConflictException;
import com.examease.repository.RoleRepository;
import com.examease.repository.UserRepository;
import com.examease.security.CustomUserDetails;
import com.examease.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private SecurityContextRepository securityContextRepository;

    @InjectMocks private AuthService authService;

    @Test
    void registerStudent_encodesPasswordAndAssignsStudentRole() {
        RegisterRequest req = new RegisterRequest("Priya Nair", "PRIYA@college.edu", "SecurePass123", "STUDENT");
        Role studentRole = new Role(RoleName.ROLE_STUDENT);

        when(userRepository.existsByEmailIgnoreCase("priya@college.edu")).thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_STUDENT)).thenReturn(Optional.of(studentRole));
        when(passwordEncoder.encode("SecurePass123")).thenReturn("$2a$10$encodedHash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        UserDto result = authService.register(req);

        assertEquals(10L, result.id());
        assertEquals("priya@college.edu", result.email());
        assertTrue(result.active());
        assertEquals(1, result.roles().size());
        assertEquals("ROLE_STUDENT", result.roles().get(0));
        verify(passwordEncoder).encode("SecurePass123");
    }

    @Test
    void registerDuplicateEmail_throwsConflict() {
        RegisterRequest req = new RegisterRequest("Duplicate User", "dup@college.edu", "Password123", "STUDENT");
        when(userRepository.existsByEmailIgnoreCase("dup@college.edu")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerAsAdmin_isRejected() {
        RegisterRequest req = new RegisterRequest("Hacker", "hack@college.edu", "Password123", "ADMIN");
        when(userRepository.existsByEmailIgnoreCase("hack@college.edu")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginValidCredentials_persistsSecurityContextAndReturnsUserDto() {
        User u = new User();
        u.setId(5L);
        u.setFullName("Rohan Verma");
        u.setEmail("rohan@college.edu");
        u.setPasswordHash("hashed");
        u.setActive(true);
        u.setRoles(Set.of(new Role(RoleName.ROLE_STUDENT)));

        CustomUserDetails cud = new CustomUserDetails(u);
        Authentication auth = new UsernamePasswordAuthenticationToken(cud, null, cud.getAuthorities());

        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(auth);
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));

        HttpServletRequest mockReq = mock(HttpServletRequest.class);
        HttpServletResponse mockRes = mock(HttpServletResponse.class);

        UserDto dto = authService.login(new LoginRequest("rohan@college.edu", "Password123"), mockReq, mockRes);

        assertEquals("rohan@college.edu", dto.email());
        assertEquals("Rohan Verma", dto.fullName());
        verify(securityContextRepository).saveContext(any(), eq(mockReq), eq(mockRes));
    }
}
