package com.examease.service;

import com.examease.dto.AuthDtos.AdminStatsDto;
import com.examease.dto.AuthDtos.UserDto;
import com.examease.dto.PageResponse;
import com.examease.dto.ResultDtos.PlatformInfoDto;
import com.examease.dto.ResultDtos.UpdatePlatformInfoRequest;
import com.examease.entity.AttemptStatus;
import com.examease.entity.PlatformInfo;
import com.examease.entity.RoleName;
import com.examease.entity.User;
import com.examease.exception.BadRequestException;
import com.examease.exception.ResourceNotFoundException;
import com.examease.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ExamRepository examRepository;
    private final ExamAttemptRepository attemptRepository;
    private final ResultRepository resultRepository;
    private final PlatformInfoRepository platformInfoRepository;
    private final AuthService authService;

    public AdminService(UserRepository userRepository,
                        ExamRepository examRepository,
                        ExamAttemptRepository attemptRepository,
                        ResultRepository resultRepository,
                        PlatformInfoRepository platformInfoRepository,
                        AuthService authService) {
        this.userRepository = userRepository;
        this.examRepository = examRepository;
        this.attemptRepository = attemptRepository;
        this.resultRepository = resultRepository;
        this.platformInfoRepository = platformInfoRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserDto> listUsers(String roleFilter, Boolean active, String search, int page, int size) {
        RoleName roleName = parseRoleFilter(roleFilter);
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));

        Page<User> result = userRepository.searchUsers(
            roleName, active, cleanSearch, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        List<UserDto> content = result.getContent().stream().map(authService::toUserDto).toList();
        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public UserDto updateUserStatus(Long targetUserId, boolean active, Long currentAdminId) {
        if (targetUserId.equals(currentAdminId) && !active) {
            throw new BadRequestException("You cannot deactivate your own administrator account.");
        }
        User user = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + targetUserId));
        user.setActive(active);
        return authService.toUserDto(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public AdminStatsDto getPlatformStats() {
        BigDecimal avg = resultRepository.findAveragePercentage();
        BigDecimal safeAvg = avg == null ? BigDecimal.ZERO : avg.setScale(2, RoundingMode.HALF_UP);
        return new AdminStatsDto(
            userRepository.count(),
            userRepository.countByRoleName(RoleName.ROLE_STUDENT),
            userRepository.countByRoleName(RoleName.ROLE_TEACHER),
            userRepository.countByActiveTrue(),
            examRepository.count(),
            examRepository.countByPublishedTrue(),
            attemptRepository.count(),
            attemptRepository.countByStatus(AttemptStatus.SUBMITTED),
            safeAvg
        );
    }

    @Transactional(readOnly = true)
    public PlatformInfoDto getPlatformInfo() {
        PlatformInfo info = platformInfoRepository.findById(1L)
            .orElseThrow(() -> new ResourceNotFoundException("Platform info not initialized."));
        return new PlatformInfoDto(
            info.getPlatformName(), info.getTagline(), info.getSupportEmail(), info.getAnnouncement(), info.getUpdatedAt()
        );
    }

    @Transactional
    public PlatformInfoDto updatePlatformInfo(UpdatePlatformInfoRequest req) {
        PlatformInfo info = platformInfoRepository.findById(1L).orElseGet(() -> {
            PlatformInfo created = new PlatformInfo();
            created.setId(1L);
            return created;
        });
        info.setPlatformName(req.platformName().trim());
        info.setTagline(req.tagline().trim());
        info.setSupportEmail(req.supportEmail().trim());
        info.setAnnouncement(req.announcement() == null ? "" : req.announcement().trim());
        PlatformInfo saved = platformInfoRepository.save(info);
        return new PlatformInfoDto(
            saved.getPlatformName(), saved.getTagline(), saved.getSupportEmail(), saved.getAnnouncement(), saved.getUpdatedAt()
        );
    }

    private RoleName parseRoleFilter(String roleFilter) {
        if (roleFilter == null || roleFilter.isBlank() || "ALL".equalsIgnoreCase(roleFilter)) {
            return null;
        }
        String r = roleFilter.trim().toUpperCase();
        if (!r.startsWith("ROLE_")) {
            r = "ROLE_" + r;
        }
        try {
            return RoleName.valueOf(r);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid role filter: " + roleFilter);
        }
    }
}
