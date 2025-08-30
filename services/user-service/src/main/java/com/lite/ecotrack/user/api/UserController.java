package com.lite.ecotrack.user.api;

import com.lite.ecotrack.user.api.dto.CreateUserRequest;
import com.lite.ecotrack.user.api.dto.UserDto;
import com.lite.ecotrack.user.domain.User;
import com.lite.ecotrack.user.repo.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "User API", description = "Auth and profile operations for EcoTrack")
public class UserController {

    private final UserRepository users;
    private final Counter userRegistrations;

    public UserController(UserRepository users, MeterRegistry registry) {
        this.users = users;
        this.userRegistrations = Counter.builder("ecotrack_user_registrations_total")
                .description("Total user registrations")
                .register(registry);
    }

    @GetMapping("/ping")
    @Operation(summary = "Ping endpoint", description = "Verifies service is reachable (for Ambassador/Env/Istio checks)")
    public ResponseEntity<Map<String, Object>> ping() {
        return ResponseEntity.ok(Map.of(
                "service", "user-service",
                "status", "ok"
        ));
    }

    @PostMapping("/register")
    @Operation(summary = "Register user", description = "Registers a user in PostgreSQL")
    public ResponseEntity<UserDto> register(@RequestBody @Valid CreateUserRequest request) {
        User user = new User();
        user.setEmail(request.email());
        user.setName(request.name());
        User saved = users.save(user);
        userRegistrations.increment();
        return ResponseEntity.ok(new UserDto(saved.getId(), saved.getEmail(), saved.getName(), saved.getCreatedAt()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user by id")
    public ResponseEntity<UserDto> getUser(@PathVariable Long id) {
        return users.findById(id)
                .map(u -> ResponseEntity.ok(new UserDto(u.getId(), u.getEmail(), u.getName(), u.getCreatedAt())))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/profile")
    @Operation(summary = "Get current user profile")
    public ResponseEntity<UserDto> getCurrentUser(Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }
        return users.findByEmail(principal.getName())
                .map(u -> ResponseEntity.ok(new UserDto(u.getId(), u.getEmail(), u.getName(), u.getCreatedAt())))
                .orElse(ResponseEntity.notFound().build());
    }
}
