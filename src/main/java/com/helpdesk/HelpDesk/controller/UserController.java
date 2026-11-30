package com.helpdesk.HelpDesk.controller;

import com.helpdesk.HelpDesk.dto.user.UpdateUserRoleRequest;
import com.helpdesk.HelpDesk.dto.user.UpdateUserStatusRequest;
import com.helpdesk.HelpDesk.dto.user.UserResponse;
import com.helpdesk.HelpDesk.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private static final Logger LOGGER = LoggerFactory.getLogger(UserController.class);
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PatchMapping("/{id}/role")
    public ResponseEntity<UserResponse> updateRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRoleRequest request
    ) {
        LOGGER.info("Received request to update user role with id {}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(userService.updateUserRole(id, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUser(
            @PathVariable Long id
    ) {
        LOGGER.info("Received request to get User with id {}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(userService.getUserById(id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<UserResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        LOGGER.info("Received request to update user status with id {}", id);

        return ResponseEntity.status(HttpStatus.OK)
                .body(userService.updateUserStatus(id, request));
    }

    @GetMapping
    public ResponseEntity<PagedModel<UserResponse>> getAllUsers(
            Pageable pageable
    ) {
        LOGGER.info("Received request to get all users");

        return ResponseEntity.status(HttpStatus.OK)
                .body(new PagedModel<>(userService.getAllUsers(pageable)));
    }

}
