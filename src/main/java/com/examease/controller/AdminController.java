package com.examease.controller;

import com.examease.dto.AuthDtos.AdminStatsDto;
import com.examease.dto.AuthDtos.UpdateStatusRequest;
import com.examease.dto.AuthDtos.UserDto;
import com.examease.dto.PageResponse;
import com.examease.dto.ResultDtos.PlatformInfoDto;
import com.examease.dto.ResultDtos.UpdatePlatformInfoRequest;
import com.examease.security.SecurityUtils;
import com.examease.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public ResponseEntity<PageResponse<UserDto>> listUsers(
        @RequestParam(required = false) String role,
        @RequestParam(required = false) Boolean active,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(adminService.listUsers(role, active, search, page, size));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<UserDto> updateUserStatus(
        @PathVariable Long id,
        @Valid @RequestBody UpdateStatusRequest request
    ) {
        return ResponseEntity.ok(adminService.updateUserStatus(id, request.active(), SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminStatsDto> stats() {
        return ResponseEntity.ok(adminService.getPlatformStats());
    }

    @GetMapping("/platform-info")
    public ResponseEntity<PlatformInfoDto> getPlatformInfo() {
        return ResponseEntity.ok(adminService.getPlatformInfo());
    }

    @PutMapping("/platform-info")
    public ResponseEntity<PlatformInfoDto> updatePlatformInfo(@Valid @RequestBody UpdatePlatformInfoRequest request) {
        return ResponseEntity.ok(adminService.updatePlatformInfo(request));
    }
}
