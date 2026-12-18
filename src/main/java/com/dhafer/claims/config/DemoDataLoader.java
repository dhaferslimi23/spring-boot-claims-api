package com.dhafer.claims.config;

import com.dhafer.claims.user.Role;
import com.dhafer.claims.user.User;
import com.dhafer.claims.user.UserRepository;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates demo staff accounts for local development. Disabled unless app.demo-data=true. */
@Component
@ConditionalOnProperty(name = "app.demo-data", havingValue = "true")
public class DemoDataLoader implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String password;

    public DemoDataLoader(UserRepository users, PasswordEncoder encoder,
                          @Value("${app.demo-password}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        create("adjuster@example.com", "Demo Adjuster", Role.ADJUSTER);
        create("admin@example.com", "Demo Admin", Role.ADMIN);
        create("member@example.com", "Demo Member", Role.MEMBER);
    }

    private void create(String email, String name, Role role) {
        if (!users.existsByEmailIgnoreCase(email)) {
            users.save(new User(email, encoder.encode(password), name, role, new BigDecimal("5000.00")));
        }
    }
}
