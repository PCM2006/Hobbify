package com.app.hobbify.controller;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.hobbify.model.BusquedaRequest;
import com.app.hobbify.model.Pagina;
import com.app.hobbify.model.PublicacionDetalle;
import com.app.hobbify.service.BusquedaService;

@RestController
@RequestMapping("/api/v1/busquedas")
class BusquedaController {

    private final BusquedaService busquedas;

    BusquedaController(BusquedaService busquedas) {
        this.busquedas = busquedas;
    }

    @GetMapping
    Pagina<PublicacionDetalle> buscar(@Valid @ModelAttribute BusquedaRequest filtros) {
        return busquedas.buscar(filtros);
    }
}
