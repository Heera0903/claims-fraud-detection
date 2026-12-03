package com.fraud.detection.service;

import com.fraud.detection.dto.auth.LoginRequest;
import com.fraud.detection.dto.auth.LoginResponse;
import com.fraud.detection.entity.User;
import com.fraud.detection.entity.UserActivity;
import com.fraud.detection.repository.UserActivityRepository;
import com.fraud.detection.repository.UserRepository;
import com.fraud.detection.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final UserActivityRepository activityRepository;
    private final long expirationMs;

    public AuthService(AuthenticationManager authenticationManager,
                       UserDetailsService userDetailsService,
                       JwtService jwtService,
                       UserRepository userRepository,
                       UserActivityRepository activityRepository,
                       @Value("${app.jwt.expiration-ms}") long expirationMs) {
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.activityRepository = activityRepository;
        this.expirationMs = expirationMs;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (!user.isEnabled()) {
            throw new DisabledException("User account is disabled");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.username(), request.password()));
        } catch (AuthenticationException ex) {
            throw new BadCredentialsException("Invalid credentials");
        }

        user.setLoginCount(user.getLoginCount() + 1);
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        UserActivity activity = new UserActivity();
        activity.setUserId(user.getId());
        activity.setUsername(user.getUsername());
        activity.setActivityType(UserActivity.Type.LOGIN.name());
        activity.setDescription("User logged in.");
        activityRepository.save(activity);

        UserDetails userDetails = userDetailsService.loadUserByUsername(request.username());
        String token = jwtService.generateToken(userDetails, user.getRole().name(), user.getId());

        return new LoginResponse(
                token,
                "Bearer",
                expirationMs,
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name()
        );
    }
}
