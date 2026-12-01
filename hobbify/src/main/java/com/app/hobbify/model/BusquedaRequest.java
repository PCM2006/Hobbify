package com.app.hobbify.model;

import java.util.List;
import java.util.Locale;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record BusquedaRequest(
        @Size(max = 160) String q,
        @Size(max = 160) String nombre,
        @Size(max = 10) List<@Size(max = 80) String> etiquetas,
        @Pattern(regexp = "lugar|taller|charla") String tipo,
        @Positive Long categoriaId,
        @Pattern(regexp = "gratis|pago") String precio,
        @Size(max = 100) String ciudad,
        Boolean destacada,
        @Pattern(regexp = "presencial|virtual|hibrida") String modalidad,
        @Min(0) Integer page,
        @Min(1) @Max(100) Integer size) {

    public BusquedaRequest {
        q = normalizar(q);
        nombre = normalizar(nombre);
        etiquetas = etiquetas == null ? List.of() : etiquetas.stream()
                .map(BusquedaRequest::normalizar).filter(valor -> valor != null).distinct().toList();
        tipo = normalizar(tipo);
        precio = normalizar(precio);
        ciudad = normalizar(ciudad);
        modalidad = normalizar(modalidad);
        page = page == null ? 0 : page;
        size = size == null ? 20 : size;
    }

    private static String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim().toLowerCase(Locale.ROOT);
    }
}
