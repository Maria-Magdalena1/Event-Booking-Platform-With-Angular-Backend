package main.web.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserProfileDTO {
    private UUID id;

    @NotBlank
    @Size(min=5,max = 30)
    private String username;

    @Email
    @NotBlank
    private String email;

    private String name;

    private Integer age;

    private LocalDateTime createdAt;

    private String role;

    private boolean active;

}
