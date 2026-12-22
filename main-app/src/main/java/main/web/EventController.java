package main.web;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import main.entities.Event;
import jakarta.validation.Valid;
import main.entities.Role;
import main.entities.User;
import main.exceptions.EventNotFoundException;
import main.microservices.AnalyticsClient;
import main.security.EventSecurity;
import main.security.UserData;
import main.services.AiService;
import main.services.UserService;
import main.web.dto.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import main.services.EventService;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.file.AccessDeniedException;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
//@Controller
//@RequestMapping("/events")
@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;
    private final UserService userService;
    private final AiService aiService;
    private final AnalyticsClient analyticsClient;
    private final EventSecurity eventSecurity;

    @Autowired
    public EventController(EventService eventService, UserService userService, AiService aiService, AnalyticsClient analyticsClient, EventSecurity eventSecurity) {
        this.eventService = eventService;
        this.userService = userService;
        this.aiService = aiService;
        this.analyticsClient = analyticsClient;
        this.eventSecurity = eventSecurity;
    }


    @GetMapping
    public ResponseEntity<List<EventPageDTO>> eventPage(
            @AuthenticationPrincipal UserData userData) {

        log.info("User accessed the events page");

        Optional<User> currentUserOpt = Optional.ofNullable(userData)
                .map(data -> userService.findById(data.getUserId()));

        List<EventPageDTO> events = eventService.findUpcomingEvents()
                .stream()
                .map(event -> {
                    EventPageDTO eventDTO = eventService.mapToEventPageDTO(event);

                    currentUserOpt.ifPresent(currentUser -> {

                        UUID creatorId = eventDTO.getCreator() != null
                                ? eventDTO.getCreator().getId()
                                : null;

                        boolean hasSeats = eventDTO.getAvailableSeats() != null
                                && eventDTO.getAvailableSeats() > 0;

                        boolean canBook = hasSeats
                                && (creatorId == null || !creatorId.equals(currentUser.getId()));

                        eventDTO.setCanBook(canBook);

                        boolean canEditDelete = eventSecurity.canEditOrDelete(
                                event.getId(),
                                currentUser.getId(),
                                currentUser.getRole().name()
                        );

                        eventDTO.setCanEditDelete(canEditDelete);
                    });

                    // currentUserOpt.ifPresent(user -> mav.addObject("isAdmin", user.getRole() == Role.ADMIN));
                    return eventDTO;
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(events);
    }

    @PostMapping("/add-event")
    public ResponseEntity<?> addEvent(
            @Valid @RequestBody EventDTO eventDTO,
            @AuthenticationPrincipal UserData userData) {

        if (eventDTO.getStartDate() != null
                && eventDTO.getEndDate() != null
                && eventDTO.getEndDate().isBefore(eventDTO.getStartDate())) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "End date must be after start date"));
        }

        try {
            User user = userService.findById(userData.getUserId());

            Event event = eventService.create(eventDTO, user);

            analyticsClient.addEvent(
                    eventService.mapToAnalytics(event)
            );

            log.info("User {} created event '{}' with id {}",
                    user.getUsername(), event.getName(), event.getId());

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(eventService.mapToDTO(event));

        } catch (IllegalArgumentException e) {
            log.warn("Failed to create event: {}", e.getMessage());

            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            log.error("Unexpected error while user {} tried to create event: {}",
                    userData.getUserId(), e.getMessage(), e);

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Failed to create event!"));
        }

    }

    @PostMapping("/description")
    public ResponseEntity<?> generateDescription(
            @Valid @RequestBody GenerateDescriptionRequest request) {

        String description = aiService.generateEventDescription(
                request.title()
        );

        return ResponseEntity.ok(
                Map.of("description", description)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventDetailsDTO> eventDetails(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserData userData) {

        log.info("Event details requested for id {}", id);

        Event event = eventService.findById(id);

        EventDetailsDTO eventDTO = eventService.mapToEventDetailsDTO(event);

        if (userData != null) {
            User currentUser = userService.findById(userData.getUserId());

            UUID creatorId = Optional.ofNullable(eventDTO.getCreator())
                    .map(UserDTO::getId)
                    .orElse(null);

            boolean canBook = (creatorId == null
                    || !creatorId.equals(currentUser.getId()))
                    && eventDTO.getAvailableSeats() != null
                    && eventDTO.getAvailableSeats() > 0;

            eventDTO.setCanBook(canBook);
        }

        return ResponseEntity.ok(eventDTO);
    }

    @PreAuthorize("@eventSecurity.canEditOrDelete(#id, authentication.principal.userId, authentication.principal.role)")
    @GetMapping("/{id}/event-edit")
    public ResponseEntity<EventDTO> showEditForm(@PathVariable UUID id) {

        log.info("Edit form data requested for event {}", id);

        Event existingEvent = eventService.findById(id);

        EventDTO eventDTO = EventDTO.builder()
                .id(existingEvent.getId())
                .name(existingEvent.getName())
                .description(existingEvent.getDescription())
                .venue(existingEvent.getVenue())
                .location(existingEvent.getLocation())
                .price(existingEvent.getPrice())
                .startDate(existingEvent.getStartDate() != null
                        ? existingEvent.getStartDate().withSecond(0).withNano(0)
                        : null)
                .endDate(existingEvent.getEndDate() != null
                        ? existingEvent.getEndDate().withSecond(0).withNano(0)
                        : null)
                .build();

        return ResponseEntity.ok(eventDTO);
    }

    //@PreAuthorize("@eventSecurity.canEditOrDelete(#id, authentication.principal.userId, authentication.principal.role)")
    //@GetMapping("/{id}/event-edit")
    //public ModelAndView showEditForm(@PathVariable UUID id) {
    //    log.info("Edit form requested for event {}", id);
    //    Event existingEvent = eventService.findById(id);
    //    if (existingEvent == null) {
    //        throw new EventNotFoundException("Event not found");
    //    }
//
    //    EventDTO eventDTO = EventDTO.builder()
    //            .id(existingEvent.getId())
    //            .name(existingEvent.getName())
    //            .description(existingEvent.getDescription())
    //            .venue(existingEvent.getVenue())
    //            .location(existingEvent.getLocation())
    //            .price(existingEvent.getPrice())
    //            .startDate(existingEvent.getStartDate() != null
    //                    ? existingEvent.getStartDate().withSecond(0).withNano(0)
    //                    : null)
    //            .endDate(existingEvent.getEndDate() != null
    //                    ? existingEvent.getEndDate().withSecond(0).withNano(0)
    //                    : null)
    //            .build();
    //    ModelAndView mav = new ModelAndView("events/event-edit");
    //    mav.addObject("event", eventDTO);
//
    //    return mav;
    //}

    @PreAuthorize("@eventSecurity.canEditOrDelete(#id, authentication.principal.userId, authentication.principal.role)")
    @PutMapping("/{id}/event-edit")
    public ResponseEntity<?> editEvent(
            @PathVariable UUID id,
            @Valid @RequestBody EditEventDTO eventDTO) {

        log.info("User submitted edit for event {}", id);

        if (eventDTO.getStartDate() != null
                && eventDTO.getEndDate() != null
                && eventDTO.getEndDate().isBefore(eventDTO.getStartDate())) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message", "End date must be after start date"));
        }

        try {
            eventService.update(id, eventDTO);

            log.info("Event {} updated successfully", id);

            return ResponseEntity.ok(
                    Map.of("message", "Event updated successfully!")
            );

        } catch (IllegalArgumentException e) {
            log.warn("Failed to update event {}: {}", id, e.getMessage());

            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    //@PreAuthorize("@eventSecurity.canEditOrDelete(#id, authentication.principal.userId, authentication.principal.role)")
    //@PutMapping("/{id}/event-edit")
    //public ModelAndView editEvent(@PathVariable UUID id,
    //                              @ModelAttribute("event") @Valid EditEventDTO eventDTO,
    //                              BindingResult bindingResult,
    //                              RedirectAttributes redirectAttributes) {
    //    log.info("User submitted edit for event {}", id);
//
    //    if (eventDTO.getStartDate() != null && eventDTO.getEndDate() != null &&
    //            eventDTO.getEndDate().isBefore(eventDTO.getStartDate())) {
//
    //        bindingResult.rejectValue(
    //                "startDate", "invalidDates", "start date must be before end date");
    //    }
//
    //    if (bindingResult.hasErrors()) {
    //        log.warn("Validation errors while editing event {}: {}", id, bindingResult.getAllErrors());
    //        ModelAndView mav = new ModelAndView("events/event-edit");
    //        mav.addObject("event", eventDTO);
    //        return mav;
    //    }
    //    eventService.update(id, eventDTO);
    //    log.info("Event {} updated successfully", id);
//
    //    redirectAttributes.addFlashAttribute("successMessage", "Event updated successfully!");
    //    return new ModelAndView("redirect:/events");
    //}

    @Transactional
    @PreAuthorize("@eventSecurity.canEditOrDelete(#id, authentication.principal.userId, authentication.principal.role)")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteEvent(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserData userData) {

        log.info("User {} is attempting to delete event {}",
                userData.getUsername(), id);

        User currentUser = userService.findById(userData.getUserId());
        eventService.delete(id, currentUser);

        log.info("Event {} deleted successfully by user {}",
                id, userData.getUsername());

        return ResponseEntity.noContent().build();
    }

//    @Transactional
//    @PreAuthorize("@eventSecurity.canEditOrDelete(#id, authentication.principal.userId, authentication.principal.role)")
//    @PostMapping("/{id}/delete")
//    public String deleteEvent(@PathVariable UUID id, Principal principal) throws AccessDeniedException {
//        log.info("User {} is attempting to delete event {}", principal.getName(), id);
//
//        User currentUser = userService.findByUsername(principal.getName());
//        eventService.delete(id, currentUser);
//
//        log.info("Event {} deleted successfully by user {}", id, principal.getName());
//        return "redirect:/events";
//    }

}
