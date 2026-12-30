package main.web.dto.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import main.entities.BookingStatus;
import main.web.dto.profile.EventProfileDTO;

import java.time.LocalDateTime;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BookingProfileDTO {

    private EventProfileDTO event;
    private LocalDateTime bookedOn;
    private int seatsBooked;
    private BookingStatus status;

}
