package com.app.hobbify.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record InscripcionItem(
        long idInscripcion,
        long idPublicacion,
        String tipo,
        String titulo,
        long idEmpresa,
        String nombreEmpresa,
        String estado,
        BigDecimal importeAcordado,
        String moneda,
        String codigoQr,
        OffsetDateTime creadaEn,
        OffsetDateTime confirmadaEn,
        OffsetDateTime inicioEn,
        String horario) {}
