package com.ticketingmesh.controller;
import com.ticketingmesh.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping("/login") @RequiredArgsConstructor
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;

    @PostMapping public ResponseEntity<?> login(@RequestBody Map<String,String> creds) {
        Authentication auth = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(creds.get("username"), creds.get("password")));
        String token = jwtUtils.generateToken(creds.get("username"));
        return ResponseEntity.ok(Map.of("token", token));
    }
}
