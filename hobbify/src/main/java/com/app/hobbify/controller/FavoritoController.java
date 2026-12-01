package com.app.hobbify.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.app.hobbify.model.PublicacionDetalle;
import com.app.hobbify.service.ActividadService;

@RestController
@RequestMapping("/api/v1/favoritos")
class FavoritoController {

    private final ActividadService actividad;

    FavoritoController(ActividadService actividad) {
        this.actividad = actividad;
    }

    @GetMapping
    List<PublicacionDetalle> listar(Principal principal) {
        return actividad.listarFavoritos(principal.getName());
    }

    @PostMapping("/{idPublicacion:[0-9]+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void agregar(Principal principal, @PathVariable long idPublicacion) {
        actividad.agregarFavorito(principal.getName(), idPublicacion);
    }

    @DeleteMapping("/{idPublicacion:[0-9]+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void quitar(Principal principal, @PathVariable long idPublicacion) {
        actividad.quitarFavorito(principal.getName(), idPublicacion);
    }
}
