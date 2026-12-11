package com.app.hobbify.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record CrearPublicacionRequest(
        @NotBlank @Pattern(regexp = "lugar|taller|charla") String tipo,
        @NotBlank @Size(max = 160) String titulo,
        @NotBlank String descripcion,
        String imagenUrl,
        Boolean destacada,
        @Pattern(regexp = "borrador|publicada|archivada") String estado,
        @Pattern(regexp = "no_aplica|abierta|cerrada") String inscripcion,
        @Positive Integer cupoMaximo,
        @DecimalMin("0.00") BigDecimal precio,
        @Pattern(regexp = "^[A-Z]{3}$") String moneda,
        // Campos de lugar
        @Size(max = 100) String ciudad,
        @Size(max = 255) String direccion,
        @Size(max = 100) String zona,
        BigDecimal latitud,
        BigDecimal longitud,
        @Positive Integer capacidad,
        String horario,
        // Campos de taller / charla
        Long idLugar,
        OffsetDateTime inicioEn,
        OffsetDateTime finEn,
        @Pattern(regexp = "presencial|virtual|hibrida") String modalidad,
        String ubicacion,
        @URL(regexp = "(?i)https?://[^\\s]+") String enlaceEnLinea,
        @Size(max = 50) String nivel,
        @Size(max = 120) String ponente,
        List<@Positive Long> categoriaIds) {}
