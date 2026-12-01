package com.app.hobbify.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CrearInscripcionRequest(@NotNull @Positive Long idPublicacion) {}
