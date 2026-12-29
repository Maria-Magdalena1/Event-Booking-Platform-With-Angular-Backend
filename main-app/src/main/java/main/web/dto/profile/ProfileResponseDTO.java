package main.web.dto.profile;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import main.web.dto.BookingDTO;
import main.web.dto.event.EventPageDTO;
import main.web.dto.user.UserDTO;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProfileResponseDTO {
    private UserDTO user;
    private List<EventPageDTO> createdEvents;
    private List<BookingDTO> bookings;
    private boolean isAdmin;
    private List<UserDTO> allUsers;
}
