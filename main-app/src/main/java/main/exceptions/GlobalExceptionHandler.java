package main.exceptions;

import lombok.extern.slf4j.Slf4j;
import main.web.dto.ErrorResponseDTO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AccessDeniedException.class)
    public ModelAndView handleAccessDenied() {
        ModelAndView mav = new ModelAndView("error/error");
        mav.addObject("code", "403");
        mav.addObject("title", "Access Denied");
        mav.addObject("message", "You cannot perform this action.");
        return mav;
    }

    @ExceptionHandler(EventNotFoundException.class)
    public ModelAndView handleEventNotFound(EventNotFoundException ex) {
        ModelAndView mav = new ModelAndView("error/error");
        mav.addObject("code", "404");
        mav.addObject("title", "Event Not Found");
        mav.addObject("message", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ModelAndView handleUserNotFound(UserNotFoundException ex) {
        ModelAndView mav = new ModelAndView("error/error");
        mav.addObject("code", "404");
        mav.addObject("title", "You cannot access this resource.");
        mav.addObject("message", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleGenericException(Exception ex) {
        log.error("Unexpected error occurred", ex);
        ModelAndView mav = new ModelAndView("error/error");
        mav.addObject("code", "500");
        mav.addObject("title", "Something went wrong");
        mav.addObject("message", "An unexpected error occurred. Please try again later.");
        return mav;
    }
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponseDTO> handleBadCredentials(
            BadCredentialsException ex) {

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorResponseDTO("Invalid username or password"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(FieldError::getDefaultMessage)
                .findFirst()
                .orElse("Invalid input");

        return ResponseEntity
                .badRequest()
                .body(new ErrorResponseDTO(message));
    }
}
