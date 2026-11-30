package com.app.hobbify.controller;

import java.security.Principal;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.app.hobbify.model.CrearInscripcionRequest;
import com.app.hobbify.model.InscripcionItem;
import com.app.hobbify.service.InscripcionService;

@RestController
@RequestMapping("/api/v1/inscripciones")
class InscripcionController {

    private final InscripcionService inscripciones;

    InscripcionController(InscripcionService inscripciones) {
        this.inscripciones = inscripciones;
    }

    @GetMapping("/mias")
    List<InscripcionItem> listarMias(Principal principal) {
        return inscripciones.listarMias(principal.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    InscripcionItem inscribirse(Principal principal, @Valid @RequestBody CrearInscripcionRequest request) {
        return inscripciones.inscribirse(principal.getName(), request.idPublicacion());
    }

    @DeleteMapping("/{id:[0-9]+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancelar(Principal principal, @PathVariable long id) {
        inscripciones.cancelar(principal.getName(), id);
    }
}
