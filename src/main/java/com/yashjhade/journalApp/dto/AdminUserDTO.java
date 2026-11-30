package com.yashjhade.journalApp.dto;

import com.yashjhade.journalApp.entity.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AdminUserDTO {
    private final String id;
    private final String userName;
    private final String email;
    private final List<String> roles;
    private final boolean sentimentAnalysis;

    public AdminUserDTO(String id, String userName, String email, List<String> roles,
                        boolean sentimentAnalysis) {
        this.id = id;
        this.userName = userName;
        this.email = email;
        this.roles = roles;
        this.sentimentAnalysis = sentimentAnalysis;
    }

    public static AdminUserDTO from(User user) {
        List<String> roles = user.getRoles() == null
                ? Collections.emptyList()
                : new ArrayList<>(user.getRoles());
        return new AdminUserDTO(
                user.getId() == null ? null : user.getId().toHexString(),
                user.getUserName(),
                user.getEmail(),
                roles,
                user.isSentimentAnalysis()
        );
    }

    public String getId() { return id; }
    public String getUserName() { return userName; }
    public String getEmail() { return email; }
    public List<String> getRoles() { return roles; }
    public boolean isSentimentAnalysis() { return sentimentAnalysis; }
}
