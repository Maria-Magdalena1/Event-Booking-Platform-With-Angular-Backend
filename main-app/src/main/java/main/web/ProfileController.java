package main.web;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import main.entities.Role;
import main.entities.User;
import main.security.UserData;
import main.services.BookingService;
import main.services.EventService;
import main.web.dto.booking.BookingProfileDTO;
import main.web.dto.profile.EditProfileDTO;
import main.web.dto.profile.EventProfileDTO;
import main.web.dto.profile.ProfileResponseDTO;
import main.web.dto.user.UserProfileDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import main.services.UserService;
import main.web.dto.user.UserDTO;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("api/user")
@AllArgsConstructor
public class ProfileController {

    private final UserService userService;
    private final EventService eventService;
    private final BookingService bookingService;

    @GetMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ProfileResponseDTO> viewProfile(
            @AuthenticationPrincipal UserData userData) {

        User user = userService.findById(userData.getUserId());

        List<EventProfileDTO> createdEvents = eventService.findEventsByCreator(user)
                .stream()
                .map(eventService::mapToEventProfileDTO)
                .toList();

        List<BookingProfileDTO> bookings = bookingService.findByUser(user)
                .stream()
                .map(bookingService::mapToProfileDTO)
                .toList();

        boolean isAdmin = user.getRole() == Role.ADMIN;

        List<UserProfileDTO> allUsers = null;

        if (isAdmin) {
            allUsers = userService.findAllUsers()
                    .stream()
                    .filter(u -> !u.getId().equals(user.getId()))
                    .map(userService::mapToProfileDTO)
                    .toList();
        }

        ProfileResponseDTO response = ProfileResponseDTO.builder()
                .user(userService.mapToDTO(user))
                .createdEvents(createdEvents)
                .bookings(bookings)
                .isAdmin(isAdmin)
                .allUsers(allUsers)
                .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/profile/edit")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<EditProfileDTO> showEditProfile(
            @AuthenticationPrincipal UserData userData) {

        EditProfileDTO user = userService.mapToProfileEditDTO(
                userService.findById(userData.getUserId())
        );
        if (user.getName() == null) user.setName("");
        if (user.getAge() == null) user.setAge(0);

        return ResponseEntity.ok(user);
    }

    @PutMapping("/profile/edit")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserDTO> editProfile(
            @Valid @RequestBody UserDTO userDTO,
            @AuthenticationPrincipal UserData userData) {

        UUID userId = userData.getUserId();

        userService.update(userId, userDTO);

        UserDTO updatedUser = userService.mapToDTO(
                userService.findById(userId)
        );

        return ResponseEntity.ok(updatedUser);
    }

    @PostMapping("/block/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> toggleBlockUser(@PathVariable UUID userId) {

        userService.toggleBlockUser(userId);

        return ResponseEntity.noContent().build();
    }
}
