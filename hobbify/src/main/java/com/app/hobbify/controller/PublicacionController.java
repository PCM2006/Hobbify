package com.app.hobbify.controller;

import java.security.Principal;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.app.hobbify.model.CrearPublicacionRequest;
import com.app.hobbify.model.PublicacionDetalle;
import com.app.hobbify.service.PublicacionService;

@RestController
@RequestMapping("/api/v1/publicaciones")
class PublicacionController {

    private final PublicacionService publicaciones;

    PublicacionController(PublicacionService publicaciones) {
        this.publicaciones = publicaciones;
    }

    @GetMapping
    List<PublicacionDetalle> listarPublicadas(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) String precio,
            @RequestParam(required = false) String ciudad,
            @RequestParam(required = false) Boolean destacada) {
        return publicaciones.listarPublicadas(q, tipo, categoriaId, precio, ciudad, destacada);
    }

    @GetMapping("/{id:[0-9]+}")
    PublicacionDetalle buscarPorId(@PathVariable long id) {
        return publicaciones.buscarPublicadaPorId(id);
    }

    @GetMapping("/mias")
    List<PublicacionDetalle> listarMias(Principal principal) {
        return publicaciones.listarMias(principal.getName());
    }

    @GetMapping("/mias/{id:[0-9]+}")
    PublicacionDetalle buscarPropiaPorId(Principal principal, @PathVariable long id) {
        return publicaciones.buscarPropiaPorId(principal.getName(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PublicacionDetalle crear(Principal principal, @Valid @RequestBody CrearPublicacionRequest request) {
        return publicaciones.crear(principal.getName(), request);
    }
}
