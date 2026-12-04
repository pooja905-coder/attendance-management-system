package com.college.attendance.controller;

import com.college.attendance.repository.FacultyRepository;
import com.college.attendance.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {
    private final StudentRepository students;
    private final FacultyRepository faculties;

    /** The JavaScript calls this first and sends the token back in a header on every POST/PUT/DELETE. */
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    /** Who is logged in? */
    @GetMapping("/me")
    public Map<String, String> me(Authentication auth) {
        String role = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).findFirst()
                .orElse("ROLE_NONE").replace("ROLE_", "");
        String username = auth.getName();
        String name = switch (role) {
            case "STUDENT" -> students.findByUserUsername(username).map(s -> s.getName()).orElse(username);
            case "FACULTY" -> faculties.findByUserUsername(username).map(f -> f.getName()).orElse(username);
            default -> username;
        };
        return Map.of("username", username, "role", role, "name", name);
    }
}
