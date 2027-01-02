package main.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import main.entities.User;
import main.exceptions.EmailRegisteredException;
import main.exceptions.UsernameTakenException;
import main.microservices.AnalyticsClient;
import main.services.AuthService;
import main.services.UserService;
import main.web.dto.AuthResponse;
import main.web.dto.user.LoginRequest;
import main.web.dto.user.UserRegistrationDTO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final UserService userService;
    private final AnalyticsClient analyticsClient;

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest loginRequest) {
        return authService.login(loginRequest);
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody UserRegistrationDTO userDTO) {

        if (!Objects.equals(
                userDTO.getPassword(),
                userDTO.getConfirmPassword())) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Passwords do not match"));
        }

        try {
            User user = userService.register(userDTO);

            analyticsClient.addUser(
                    userService.mapToAnalyticDTO(user)
            );

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of("message", "Registration Successful"));

        } catch (UsernameTakenException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Username taken"));

        } catch (EmailRegisteredException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email already taken"));
        }
    }
}
