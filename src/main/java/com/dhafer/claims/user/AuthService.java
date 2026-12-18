package com.dhafer.claims.user;

import com.dhafer.claims.security.JwtService;
import com.dhafer.claims.user.AuthDtos.*;
import com.dhafer.claims.web.ConflictException;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final BigDecimal defaultAnnualLimit;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt,
                       @Value("${app.default-annual-limit}") BigDecimal defaultAnnualLimit) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.defaultAnnualLimit = defaultAnnualLimit;
    }

    @Transactional
    public UserResponse register(RegisterRequest req) {
        if (users.existsByEmailIgnoreCase(req.email())) {
            throw new ConflictException("Email already registered");
        }
        User u = users.save(new User(req.email().toLowerCase(), encoder.encode(req.password()),
                req.fullName(), Role.MEMBER, defaultAnnualLimit));
        return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getRole());
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest req) {
        User u = users.findByEmailIgnoreCase(req.email())
                .filter(found -> encoder.matches(req.password(), found.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        return new TokenResponse(jwt.generate(u.getEmail(), u.getRole()), "Bearer",
                jwt.expirationSeconds(), u.getRole().name());
    }
}
