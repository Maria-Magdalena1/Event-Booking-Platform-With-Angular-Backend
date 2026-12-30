package main.web.dto.profile;

import jakarta.validation.constraints.NotBlank;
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
public class EventProfileDTO {

    private UUID id;

    @NotBlank
    private String name;

    private LocalDateTime startDate;
    private LocalDateTime endDate;

    private Integer totalSeats;

    private Integer availableSeats;
}
