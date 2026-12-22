package com.examease.controller;

import com.examease.dto.ResultDtos.PlatformInfoDto;
import com.examease.service.AdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final AdminService adminService;

    public PublicController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/platform-info")
    public ResponseEntity<PlatformInfoDto> platformInfo() {
        return ResponseEntity.ok(adminService.getPlatformInfo());
    }
}
