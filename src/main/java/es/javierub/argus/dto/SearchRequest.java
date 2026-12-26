package es.javierub.argus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SearchRequest {
    @NotBlank
    private String projectRoot;

    @NotBlank
    private String question;

    @NotNull
    @Positive
    private Integer k = 5;
}
