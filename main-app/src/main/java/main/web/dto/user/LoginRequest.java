package main.web.dto.user;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequest {
    @Size(min = 5, max = 30, message = "Username length must be between 5 and 30 symbols.")
    private String username;

    @Size(min = 6, max = 12, message = "Password length must be between 6 and 12 symbols.")
    private String password;
}
