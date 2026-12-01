package com.app.hobbify.model;

import java.time.OffsetDateTime;

public record NotificacionItem(
        long id,
        Long idPublicacion,
        String titulo,
        String mensaje,
        boolean leida,
        OffsetDateTime creadaEn) {}
