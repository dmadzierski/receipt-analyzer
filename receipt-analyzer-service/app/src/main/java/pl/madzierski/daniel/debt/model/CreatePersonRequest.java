package pl.madzierski.daniel.debt.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePersonRequest(
    @NotBlank
    @Size(max = 100)
    String name) {
}
