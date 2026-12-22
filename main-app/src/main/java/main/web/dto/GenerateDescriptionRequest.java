package main.web.dto;

import jakarta.validation.constraints.NotBlank;

public record GenerateDescriptionRequest(
        @NotBlank String title
) {
}
