package com.efforttracker.api.security;

import com.efforttracker.api.common.exception.UnauthorizedException;
import com.efforttracker.api.people.Person;
import com.efforttracker.api.people.PersonRepository;
import com.efforttracker.api.security.dto.LoginRequest;
import com.efforttracker.api.security.dto.LoginResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final PersonRepository personRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(PersonRepository personRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.personRepository = personRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    // Overrides the global security requirement (OpenApiConfig) so Swagger UI
    // shows this one endpoint unlocked - it has to be callable without a
    // token, since a token is what it hands out.
    @SecurityRequirements
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        // Same exception for "no such email" and "wrong password" - telling
        // them apart would let a caller enumerate which emails have accounts.
        Person person = personRepository.findByEmailIgnoreCase(request.email())
                .filter(Person::isActive)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), person.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        String token = jwtService.generateToken(person);
        LoginResponse response = new LoginResponse(
                token, person.getId(), person.getFullName(), person.getEmail(), person.getRole().name());
        return ResponseEntity.ok(response);
    }
}
