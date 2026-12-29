package main.web;

import main.entities.User;
import main.security.UserData;
import main.services.EventService;
import main.services.UserService;
import main.web.dto.event.EventDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController("/api")
@RequestMapping
public class IndexController {

    private final UserService userService;
    private final EventService eventService;

    @Autowired
    public IndexController(UserService userService, EventService eventService) {
        this.userService = userService;
        this.eventService = eventService;
    }

    @GetMapping("/home")
    public ResponseEntity<List<EventDTO>> getUpcomingEvents(
            @AuthenticationPrincipal UserData userData) {

        User user = userService.findById(userData.getUserId());

        List<EventDTO> events = eventService.findUpcomingEvents()
                .stream()
                .map(event -> {
                    EventDTO dto = eventService.mapToDTO(event);

                    UUID creatorId = dto.getCreator() != null
                            ? dto.getCreator().getId()
                            : null;

                    boolean canBook = dto.getAvailableSeats() != null
                            && dto.getAvailableSeats() > 0
                            && (creatorId == null || !creatorId.equals(user.getId()));

                    dto.setCanBook(canBook);

                    return dto;
                })
                .limit(5)
                .collect(Collectors.toList());

        return ResponseEntity.ok(events);
    }
}
