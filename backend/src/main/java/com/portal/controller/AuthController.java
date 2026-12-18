package com.portal.controller;

import com.portal.dto.AuthDtos.*;
import com.portal.service.AuthService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/college/register")
    public AuthResponse registerCollege(@Valid @RequestBody CollegeRegistration request) { return auth.register(request); }
    @PostMapping("/student/register")
    public AuthResponse registerStudent(@Valid @RequestBody StudentRegistration request) { return auth.register(request); }
    @PostMapping("/company/register")
    public AuthResponse registerCompany(@Valid @RequestBody CompanyRegistration request) { return auth.register(request); }
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) { return auth.login(request); }
    @GetMapping("/accounts")
    public Map<String, Object> accounts() { return auth.listLoginAccounts(); }
}
