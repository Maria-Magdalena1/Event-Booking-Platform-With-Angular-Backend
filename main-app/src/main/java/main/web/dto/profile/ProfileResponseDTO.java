package main.web.dto.profile;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import main.web.dto.booking.BookingProfileDTO;
import main.web.dto.event.EventPageDTO;
import main.web.dto.user.UserDTO;
import main.web.dto.user.UserProfileDTO;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProfileResponseDTO {
    private UserDTO user;
    private List<EventProfileDTO> createdEvents;
    private List<BookingProfileDTO> bookings;
    private boolean isAdmin;
    private List<UserProfileDTO> allUsers;
}
