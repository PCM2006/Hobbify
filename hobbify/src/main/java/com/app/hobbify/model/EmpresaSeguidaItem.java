package com.app.hobbify.model;

import java.time.OffsetDateTime;

public record EmpresaSeguidaItem(
        long idEmpresa,
        String nombreComercial,
        String descripcion,
        String colorPrincipal,
        OffsetDateTime seguidoEn) {}
