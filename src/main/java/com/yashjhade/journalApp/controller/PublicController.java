package com.yashjhade.journalApp.controller;

import com.yashjhade.journalApp.dto.UserDTO;
import com.yashjhade.journalApp.entity.User;
import com.yashjhade.journalApp.repository.UserRepository;
import com.yashjhade.journalApp.service.UserService;
import com.yashjhade.journalApp.utilis.JwtUtil;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import org.springframework.web.bind.annotation.*;

import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/public")
@Slf4j
@Tag(name = "Public APIs")
public class PublicController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtUtil jwtUtil;

    public PublicController(
            UserService userService,
            UserRepository userRepository,
            AuthenticationManager authenticationManager,
            UserDetailsService userDetailsService,
            JwtUtil jwtUtil) {

        this.userService = userService;
        this.userRepository = userRepository;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/health-check")
    public String testPublic() {
        return "This is public!";
    }

    @PostMapping("/signup")
    @Operation(summary = "Signup user")
    public ResponseEntity<String> signup(
            @RequestBody UserDTO user) {

        if (userRepository.findByEmail(user.getEmail()) != null) {
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body("User with this email already exists");
        }

        if (userRepository.findByUserName(user.getUserName()) != null) {
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body("Username already exists");
        }

        User newUser = new User();

        newUser.setEmail(user.getEmail());
        newUser.setUserName(user.getUserName());
        newUser.setPassword(user.getPassword());
        newUser.setSentimentAnalysis(user.isSentimentAnalysis());

        try {
            userService.saveNewUser(newUser);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body("User created successfully");

        } catch (DuplicateKeyException exception) {

            log.warn(
                    "Signup rejected because a unique value already exists"
            );

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body("Username or email already exists");
        }
    }

    @PostMapping("/login")
    @Operation(summary = "Login user")
    public ResponseEntity<String> loginuser(
            @RequestBody UserDTO user) {

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            user.getUserName(),
                            user.getPassword()
                    )
            );

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(
                            user.getUserName()
                    );

            String jwt =
                    jwtUtil.generateToken(userDetails.getUsername());

            return ResponseEntity.ok(jwt);

        } catch (BadCredentialsException exception) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Incorrect username or password");

        } catch (AuthenticationException exception) {

            log.warn(
                    "Authentication failed for login request"
            );

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Authentication failed");
        }
    }
}