package main.web.dto.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import main.entities.BookingStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BookingResponseDTO {
    private UUID id;
    private UUID eventId;
    private String eventName;
    private int seatsBooked;
    private double totalPrice;
    private BookingStatus status;
    private LocalDateTime bookedOn;
}
