package com.example.Nurse;

import com.example.Nurse.entity.Users;
import com.example.Nurse.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.findByEmail("admin@chathracare.com").isEmpty()) {
            Users admin = Users.builder()
                    .name("Admin")
                    .email("admin@chathracare.com")
                    .phoneNumber("+918247216152")
                    .password(passwordEncoder.encode("Admin@123"))
                    .role(Users.Role.ADMIN)
                    .isActive(true)
                    .build();
            userRepository.save(admin);
            System.out.println("=== DEFAULT ADMIN CREATED ===");
            System.out.println("Email   : admin@chathracare.com");
            System.out.println("Password: Admin@123");
            System.out.println("Phone Number: +918247216152");
            System.out.println("==============================");
        }
    }
}
