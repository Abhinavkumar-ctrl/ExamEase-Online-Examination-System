package com.examease;

import com.examease.dto.AuthDtos.AdminStatsDto;
import com.examease.dto.AuthDtos.UserDto;
import com.examease.entity.AttemptStatus;
import com.examease.entity.Role;
import com.examease.entity.RoleName;
import com.examease.entity.User;
import com.examease.exception.BadRequestException;
import com.examease.repository.*;
import com.examease.service.AdminService;
import com.examease.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private ExamRepository examRepository;
    @Mock private ExamAttemptRepository attemptRepository;
    @Mock private ResultRepository resultRepository;
    @Mock private PlatformInfoRepository platformInfoRepository;
    @Mock private AuthService authService;

    @InjectMocks private AdminService adminService;

    @Test
    void updateUserStatus_preventsSelfDeactivation() {
        assertThrows(BadRequestException.class, () -> adminService.updateUserStatus(1L, false, 1L));
    }

    @Test
    void updateUserStatus_deactivatesTargetUser() {
        User student = new User();
        student.setId(2L);
        student.setFullName("Student Two");
        student.setEmail("s2@college.edu");
        student.setActive(true);
        student.setRoles(Set.of(new Role(RoleName.ROLE_STUDENT)));

        when(userRepository.findById(2L)).thenReturn(Optional.of(student));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(authService.toUserDto(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            return new UserDto(u.getId(), u.getFullName(), u.getEmail(), u.isActive(), List.of("ROLE_STUDENT"), LocalDateTime.now());
        });

        UserDto result = adminService.updateUserStatus(2L, false, 1L);
        assertFalse(result.active());
    }

    @Test
    void getPlatformStats_aggregatesCountsAndAverage() {
        when(userRepository.count()).thenReturn(12L);
        when(userRepository.countByRoleName(RoleName.ROLE_STUDENT)).thenReturn(9L);
        when(userRepository.countByRoleName(RoleName.ROLE_TEACHER)).thenReturn(2L);
        when(userRepository.countByActiveTrue()).thenReturn(11L);
        when(examRepository.count()).thenReturn(4L);
        when(examRepository.countByPublishedTrue()).thenReturn(3L);
        when(attemptRepository.count()).thenReturn(20L);
        when(attemptRepository.countByStatus(AttemptStatus.SUBMITTED)).thenReturn(18L);
        when(resultRepository.findAveragePercentage()).thenReturn(new BigDecimal("78.456"));

        AdminStatsDto stats = adminService.getPlatformStats();
        assertEquals(12L, stats.totalUsers());
        assertEquals(9L, stats.totalStudents());
        assertEquals(new BigDecimal("78.46"), stats.averagePercentage());
    }
}
