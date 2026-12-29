package main.web.dto.booking;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import main.entities.BookingStatus;

import java.util.UUID;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ConfirmBookingDTO {
    @NotNull
    private UUID bookingId;

    @NotNull
    private String eventName;
    @Min(1)
    private int seatsBooked;

    @NotNull
    private BookingStatus status;
}
