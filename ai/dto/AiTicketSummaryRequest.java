
package com.tms.demo.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiTicketSummaryRequest {

    @NotBlank(message = "Ticket subject cannot be empty")
    @Size(max = 200, message = "Subject cannot exceed 200 characters")
    private String subject;

    @NotBlank(message = "Ticket description cannot be empty")
    @Size(max = 4000, message = "Description cannot exceed 4000 characters")
    private String description;
}
