package main.services;

import lombok.RequiredArgsConstructor;
import main.entities.User;
import main.security.JwtService;
import main.web.dto.AuthResponse;
import main.web.dto.User.LoginRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public AuthResponse login(LoginRequest loginRequest) {
        User user = userService.findByUsername(loginRequest.getUsername());

        boolean matches = passwordEncoder.matches(
                loginRequest.getPassword(),
                user.getPassword()
        );

        log.info("Password matches: {}", matches);


        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getUsername(),
                        loginRequest.getPassword()
                )
        );

        log.info("Authentication successful: {}", authentication.isAuthenticated());
        log.info("Authorities: {}", authentication.getAuthorities());

        UserDetails userDetails =
                (UserDetails) authentication.getPrincipal();

        String token = jwtService.generateToken(userDetails);

        log.info("JWT generated successfully: {}", token != null && !token.isBlank());

        return new AuthResponse(token, "Bearer");
    }
}
