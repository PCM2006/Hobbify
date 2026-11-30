package com.app.hobbify.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CrearResenaRequest(
        @NotNull @Positive Long idInscripcion,
        @NotNull @Min(1) @Max(5) Short puntuacion,
        String comentario) {}
