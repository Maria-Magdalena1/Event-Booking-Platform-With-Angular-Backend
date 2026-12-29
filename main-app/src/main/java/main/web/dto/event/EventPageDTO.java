package main.web.dto.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import main.web.dto.user.UserDTO;

import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EventPageDTO {

    private UUID id;

    @NotBlank
    private String name;

    @NotBlank
    private String venue;

    @NotBlank
    private String location;

    @NotNull
    @PositiveOrZero
    private double price;

    private Integer availableSeats;

    private UserDTO creator;

    private boolean canBook;

    private boolean canEditDelete;
}
