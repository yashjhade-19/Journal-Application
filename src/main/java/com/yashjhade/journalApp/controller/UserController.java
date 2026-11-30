package com.yashjhade.journalApp.controller;


import com.yashjhade.journalApp.api.response.WeatherResponse;
import com.yashjhade.journalApp.entity.User;
import com.yashjhade.journalApp.repository.UserRepository;
import com.yashjhade.journalApp.service.UserService;
import com.yashjhade.journalApp.service.WeatherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/user")
@Tag(name = "User APIs", description = "Read, Update & Delete User")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/test")
    public String testPublic() {
        return "This is  verified User!";
    }

    @GetMapping("/me")
    @Operation(summary = "Get the current user's profile and roles")
    public ResponseEntity<?> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        User user = userService.findByUserName(authentication.getName());

        if (user == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("userName", user.getUserName());
        profile.put("email", user.getEmail());
        profile.put("roles", user.getRoles() == null ? Collections.emptyList() : user.getRoles());
        return ResponseEntity.ok(profile);
    }

@PutMapping
@Operation(summary="Update user by id")
    public ResponseEntity<?> updateUser(@RequestBody User user){
    Authentication authentication=SecurityContextHolder.getContext().getAuthentication();
    String userName= authentication.getName();

User userIndb=userService.findByUserName(userName);
if(userIndb !=null){

    userIndb.setUserName(user.getUserName());
    userIndb.setPassword(user.getPassword());
userService.saveNewUser(userIndb);
}
return new ResponseEntity<>(HttpStatus.NO_CONTENT);
}

@DeleteMapping
@Operation(summary="Delete user by id")
    public ResponseEntity<?> deleteUserBYId() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    userRepository.deleteByUserName(authentication.getName());
    return new ResponseEntity<>(HttpStatus.NO_CONTENT);
}


}
