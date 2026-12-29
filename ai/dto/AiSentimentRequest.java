
package com.tms.demo.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiSentimentRequest {

    @NotBlank(message = "Ticket message cannot be empty")
    @Size(max = 4000, message = "Message cannot exceed 4000 characters")
    private String message;
}
