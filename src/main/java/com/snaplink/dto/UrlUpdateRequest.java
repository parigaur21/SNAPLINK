package com.snaplink.dto;

import com.snaplink.validation.HttpUrl;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UrlUpdateRequest {

    @NotBlank(message = "Original URL must not be blank")
    @Size(max = 2048, message = "URL must be at most 2048 characters")
    @HttpUrl
    private String originalUrl;

    @Size(min = 3, max = 20, message = "Custom alias must be between 3 and 20 characters")
    @Pattern(
        regexp = "^[a-zA-Z0-9_-]*$",
        message = "Custom alias must contain only alphanumeric characters, hyphens, or underscores"
    )
    private String customAlias;

    // Checked in the service: an already expired link must stay editable.
    private Instant expiresAt;

    private boolean active;
}
