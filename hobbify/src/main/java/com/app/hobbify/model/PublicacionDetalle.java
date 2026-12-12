package com.app.hobbify.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record PublicacionDetalle(
        long id,
        long idEmpresa,
        String nombreEmpresa,
        String tipo,
        String titulo,
        String descripcion,
        String imagenUrl,
        boolean destacada,
        String estado,
        String inscripcion,
        Integer cupoMaximo,
        long cuposOcupados,
        BigDecimal precio,
        String moneda,
        OffsetDateTime creadaEn,
        OffsetDateTime publicadaEn,
        String ciudad,
        String direccion,
        String zona,
        BigDecimal latitud,
        BigDecimal longitud,
        Integer capacidad,
        String horario,
        Long idLugar,
        OffsetDateTime inicioEn,
        OffsetDateTime finEn,
        String modalidad,
        String ubicacion,
        String enlaceEnLinea,
        String nivel,
        String ponente,
        List<CategoriaItem> categorias,
        long visitas) {}
