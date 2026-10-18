package com.yashjhade.journalApp.controller;

import com.yashjhade.journalApp.entity.User;
import com.yashjhade.journalApp.repository.UserRepository;
import com.yashjhade.journalApp.utilis.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/auth/google")
@Slf4j
public class GoogleAuthController {

    @Value("${spring.security.oauth2.client.registration.google.client-id}")
    private String clientId;

    @Value("${spring.security.oauth2.client.registration.google.client-secret}")
    private String clientSecret;

    @Value("${google.redirect.uri}")
    private String redirectUri;

    @Value("${frontend.url}")
    private String frontendUrl;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Operation(summary = "Get Google OAuth2 URL")
    @GetMapping("/url")
    public ResponseEntity<String> getGoogleAuthUrl() {

        String authUrl =
                "https://accounts.google.com/o/oauth2/auth?" +
                        "client_id=" + clientId +
                        "&redirect_uri=" + URLEncoder.encode(
                        redirectUri, StandardCharsets.UTF_8) +
                        "&response_type=code" +
                        "&scope=email%20profile" +
                        "&access_type=offline" +
                        "&prompt=consent";

        return ResponseEntity.ok(authUrl);
    }

    @GetMapping("/callback")
    public void handleGoogleCallback(
            @RequestParam String code,
            HttpServletResponse response) throws IOException {

        try {
            // Step 1: Exchange the authorization code for Google tokens.
            String tokenEndpoint =
                    "https://oauth2.googleapis.com/token";

            MultiValueMap<String, String> params =
                    new LinkedMultiValueMap<>();

            params.add("code", code);
            params.add("client_id", clientId);
            params.add("client_secret", clientSecret);
            params.add("redirect_uri", redirectUri);
            params.add("grant_type", "authorization_code");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(
                    MediaType.APPLICATION_FORM_URLENCODED);

            HttpEntity<MultiValueMap<String, String>> request =
                    new HttpEntity<>(params, headers);

            ResponseEntity<Map> tokenResponse =
                    restTemplate.postForEntity(
                            tokenEndpoint, request, Map.class);

            if (!tokenResponse.getStatusCode().is2xxSuccessful()
                    || tokenResponse.getBody() == null) {

                response.sendRedirect(
                        frontendUrl + "/login?error=token_failed");
                return;
            }

            // Step 2: Obtain the Google user's identity information.
            String idToken =
                    (String) tokenResponse.getBody().get("id_token");

            if (idToken == null || idToken.isEmpty()) {
                response.sendRedirect(
                        frontendUrl + "/login?error=userinfo_failed");
                return;
            }

            String userInfoUrl =
                    "https://oauth2.googleapis.com/tokeninfo?id_token="
                            + URLEncoder.encode(
                            idToken, StandardCharsets.UTF_8);

            ResponseEntity<Map> userInfoResponse =
                    restTemplate.getForEntity(
                            userInfoUrl, Map.class);

            if (!userInfoResponse.getStatusCode().is2xxSuccessful()
                    || userInfoResponse.getBody() == null) {

                response.sendRedirect(
                        frontendUrl + "/login?error=userinfo_failed");
                return;
            }

            Map<String, Object> userInfo =
                    userInfoResponse.getBody();

            String email = (String) userInfo.get("email");
            String name = (String) userInfo.get("name");

            if (email == null || email.trim().isEmpty()) {
                response.sendRedirect(
                        frontendUrl + "/login?error=userinfo_failed");
                return;
            }

            // Step 3: Find or create the application user.
            User user = userRepository.findByEmail(email);

            if (user == null) {
                user = new User();
                user.setEmail(email);
                user.setUserName(
                        name != null && !name.trim().isEmpty()
                                ? name
                                : email.split("@")[0]);

                user.setPassword(
                        passwordEncoder.encode(
                                UUID.randomUUID().toString()));

                user.setRoles(Collections.singletonList("USER"));

                user = userRepository.save(user);
            }

            // Step 4: Generate the Journal App's JWT.
            String jwtToken =
                    jwtUtil.generateToken(user.getUserName());

            // Log non-sensitive information only.
            log.info("Google login completed for an application user.");

            // Step 5: Redirect to the frontend authentication handler.
            String frontendRedirectUrl =
                    frontendUrl + "/auth-handler"
                            + "?token=" + URLEncoder.encode(
                            jwtToken, StandardCharsets.UTF_8)
                            + "&username=" + URLEncoder.encode(
                            user.getUserName(), StandardCharsets.UTF_8)
                            + "&email=" + URLEncoder.encode(
                            user.getEmail(), StandardCharsets.UTF_8);

            response.sendRedirect(frontendRedirectUrl);

        } catch (Exception e) {
            // Do not log authorization codes, tokens, or secrets.
            log.error("Google authentication failed: {}",
                    e.getClass().getSimpleName());

            response.sendRedirect(
                    frontendUrl + "/login?error=server_error");
        }
    }
}