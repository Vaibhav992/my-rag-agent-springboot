package com.airesearch.controller;

import com.airesearch.dto.AuthDtos.UserResponse;
import com.airesearch.security.CurrentUserId;
import com.airesearch.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    UserResponse me(@CurrentUserId UUID userId) {
        return userService.get(userId);
    }
}
