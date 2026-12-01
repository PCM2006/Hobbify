package com.app.hobbify.model;

import java.time.OffsetDateTime;

public record ResenaItem(
        long idInscripcion,
        String nombreUsuario,
        short puntuacion,
        String comentario,
        OffsetDateTime creadaEn) {}
