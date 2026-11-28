package com.airesearch.system.web;

import com.airesearch.system.application.SystemInfoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
@Tag(name = "System")
class SystemInfoController {

    private final SystemInfoService systemInfoService;
    private final SystemInfoMapper systemInfoMapper;

    SystemInfoController(SystemInfoService systemInfoService, SystemInfoMapper systemInfoMapper) {
        this.systemInfoService = systemInfoService;
        this.systemInfoMapper = systemInfoMapper;
    }

    @GetMapping("/info")
    @Operation(summary = "Describe the running application")
    SystemInfoResponse info() {
        return systemInfoMapper.toResponse(systemInfoService.currentInfo());
    }
}
