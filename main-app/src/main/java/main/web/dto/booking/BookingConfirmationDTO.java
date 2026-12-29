package main.web.dto.booking;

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
public class BookingConfirmationDTO {
    private UUID bookingId;
    private UUID eventId;
    private String eventName;
    private int seatsBooked;
    private BookingStatus status;
    private double totalPrice;
    private String pdfFileName;
    private String googleCalendarLink;
    private String message;
    private String qrCodeBase64;
}
