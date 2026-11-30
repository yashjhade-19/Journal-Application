package com.yashjhade.journalApp.controller;


import com.yashjhade.journalApp.dto.AdminUserDTO;
import com.yashjhade.journalApp.dto.UserDTO;
import com.yashjhade.journalApp.entity.User;
import com.yashjhade.journalApp.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin")
@Tag(name = "Admin APIs")
public class AdminController {
    @Autowired
    private UserService userService;

    @GetMapping("/all-users")
    @Operation(summary="Get all user ")
    public ResponseEntity<List<AdminUserDTO>> getAllUsers() {
        List<User> all = userService.getAll();
        List<AdminUserDTO> response = all == null
                ? Collections.emptyList()
                : all.stream().map(AdminUserDTO::from).collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/create-admin-user")
    @Operation(summary="Create Admin")
    public ResponseEntity<?> createuser(@RequestBody UserDTO request) {
        if (request.getUserName() == null || request.getUserName().trim().isEmpty()
                || request.getEmail() == null || request.getEmail().trim().isEmpty()
                || request.getPassword() == null || request.getPassword().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Collections.singletonMap("message", "Username, email, and password are required"));
        }

        User user = new User();
        user.setUserName(request.getUserName());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword());
        user.setSentimentAnalysis(request.isSentimentAnalysis());

        try {
            User createdUser = userService.saveAdmin(user);
            return new ResponseEntity<>(AdminUserDTO.from(createdUser), HttpStatus.CREATED);
        } catch (DuplicateKeyException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Collections.singletonMap("message", "Username or email already exists"));
        }
    }
}
