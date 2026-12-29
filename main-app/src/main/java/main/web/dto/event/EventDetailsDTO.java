package main.web.dto.event;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import main.web.dto.user.UserDTO;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EventDetailsDTO {
    private UUID id;

    @NotBlank
    private String name;

    @NotBlank
    private String description;

    @NotBlank
    private String venue;

    @NotBlank
    private String location;

    @NotNull
    @PositiveOrZero
    private double price;

    @NotNull
    @Future(message = "Start date must be in the future")
    private LocalDateTime startDate;

    @NotNull
    @Future(message = "End date must be in the future")
    private LocalDateTime endDate;

    private Integer availableSeats;

    private UserDTO creator;
    private boolean canBook;
}
