
package com.tms.demo.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiRequest {

    @NotBlank(message = "Question cannot be empty")
    @Size(max = 4000, message = "Question cannot exceed 4000 characters")
    private String question;
}
