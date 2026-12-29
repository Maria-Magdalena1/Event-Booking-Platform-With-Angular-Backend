package main.web;

import lombok.extern.slf4j.Slf4j;
import main.entities.Booking;
import main.entities.Event;
import main.entities.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import main.exceptions.BookingAlreadyCancelledException;
import main.exceptions.BookingAlreadyConfirmedException;
import main.exceptions.NotFoundBookingException;
import main.microservices.AnalyticsClient;
import main.security.UserData;
import main.services.*;
import main.web.dto.booking.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final EventService eventService;
    private final UserService userService;
    private final PdfService pdfService;
    private final BookingReminderService bookingReminderService;
    private final AnalyticsClient analyticsClient;

    @PostMapping("/create/{eventId}")
    public ResponseEntity<?> createBooking(
            @PathVariable UUID eventId,
            @Valid @RequestBody CreateBookingDTO bookingDTO,
            @AuthenticationPrincipal UserData userData) {

        Event event = eventService.findById(eventId);

        if (bookingDTO.getSeatsBooked() <= 0 ||
                bookingDTO.getSeatsBooked() > event.getAvailableSeats()) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid number of seats selected."));
        }

        User user = userService.findByUsername(userData.getUsername());

        Booking booking = bookingService.createBooking(
                user,
                event,
                bookingDTO.getSeatsBooked()
        );

        BookingResponseDTO response = BookingResponseDTO.builder()
                .id(booking.getId())
                .eventId(event.getId())
                .eventName(event.getName())
                .seatsBooked(booking.getSeatsBooked())
                .totalPrice(booking.getTotalPrice())
                .status(booking.getStatus())
                .bookedOn(booking.getBookedOn())
                .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/confirm/{bookingId}")
    public ResponseEntity<BookingConfirmationDTO> showConfirmation(
            @PathVariable UUID bookingId) {

        Booking booking = bookingService.getBooking(bookingId);

        if (booking == null) {
            return ResponseEntity.notFound().build();
        }

        BookingConfirmationDTO dto = bookingService.mapToBookingConfirmationDTO(booking);
        dto.setGoogleCalendarLink(
                bookingReminderService.getGoogleCalendarLink(
                        booking.getEvent().getName(),
                        "Booking for " + booking.getUser().getName()
                                + " (" + booking.getUser().getEmail() + ") "
                                + booking.getEvent().getDescription(),
                        booking.getEvent().getStartDate(),
                        booking.getEvent().getEndDate()
                )
        );

        dto.setMessage("Your booking details.");

        return ResponseEntity.ok(dto);
    }

    @PostMapping("/confirm/{bookingId}")
    public ResponseEntity<?> confirmBooking(@PathVariable UUID bookingId) {

        try {
            Booking booking = bookingService.confirmBooking(bookingId);

            File pdf = pdfService.generateBookingPdf(
                    booking.getUser().getName(),
                    booking.getUser().getEmail(),
                    booking.getEvent().getName(),
                    booking.getEvent().getStartDate(),
                    booking.getEvent().getEndDate(),
                    booking.getSeatsBooked(),
                    LocalDateTime.now(),
                    booking.getTotalPrice()
            );
            booking.setPdfFileName(pdf.getName());
            bookingService.save(booking);

            String googleCalendarLink = bookingReminderService.getGoogleCalendarLink(
                    booking.getEvent().getName(),
                    "Booking for " + booking.getUser().getName()
                            + " (" + booking.getUser().getEmail() + ") "
                            + booking.getEvent().getDescription(),
                    booking.getEvent().getStartDate(),
                    booking.getEvent().getEndDate()
            );

            BookingAnalyticsDTO bookingDTO = new BookingAnalyticsDTO();
            bookingDTO.setId(booking.getId());
            bookingDTO.setEventId(booking.getEvent().getId());
            bookingDTO.setUserId(booking.getUser().getId());
            bookingDTO.setSeatsBooked(booking.getSeatsBooked());
            bookingDTO.setPrice(booking.getTotalPrice());

            analyticsClient.confirmBooking(bookingDTO);

            BookingConfirmationDTO response = BookingConfirmationDTO.builder()
                    .bookingId(booking.getId())
                    .eventId(booking.getEvent().getId())
                    .eventName(booking.getEvent().getName())
                    .seatsBooked(booking.getSeatsBooked())
                    .status(booking.getStatus())
                    .totalPrice(booking.getTotalPrice())
                    .pdfFileName(pdf.getName())
                    .googleCalendarLink(googleCalendarLink)
                    .message("Your booking has been confirmed successfully!")
                    .qrCodeBase64(booking.getQrCodeBase64())
                    .build();

            return ResponseEntity.ok(response);

        } catch (NotFoundBookingException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Booking not found."));

        } catch (BookingAlreadyConfirmedException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "This booking is already confirmed."));

        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "message",
                            "An unexpected error occurred while confirming the booking."
                    ));
        }
    }

    @PutMapping("/cancel/{id}")
    public ResponseEntity<?> cancelBooking(@PathVariable UUID id) {

        try {
            Booking booking = bookingService.cancelBooking(id);

            ConfirmBookingDTO dto = ConfirmBookingDTO.builder()
                    .bookingId(booking.getId())
                    .eventName(booking.getEvent().getName())
                    .seatsBooked(booking.getSeatsBooked())
                    .status(booking.getStatus())
                    .build();

            return ResponseEntity.ok(dto);

        } catch (NotFoundBookingException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Booking not found."));

        } catch (BookingAlreadyCancelledException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "This booking has already been cancelled."));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "message",
                            "An unexpected error occurred while cancelling the booking."
                    ));
        }
    }

    @GetMapping("/download/{fileName}")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable String fileName) throws IOException {
        File file = new File(fileName);
        byte[] pdfBytes = Files.readAllBytes(file.toPath());

        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=" + file.getName())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

}
