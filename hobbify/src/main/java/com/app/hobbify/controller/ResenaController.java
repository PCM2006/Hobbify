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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.app.hobbify.model.CrearResenaRequest;
import com.app.hobbify.model.ResenaItem;
import com.app.hobbify.service.ResenaService;

@RestController
@RequestMapping("/api/v1/resenas")
class ResenaController {

    private final ResenaService resenas;

    ResenaController(ResenaService resenas) {
        this.resenas = resenas;
    }

    @GetMapping("/publicacion/{idPublicacion:[0-9]+}")
    List<ResenaItem> listarPorPublicacion(@PathVariable long idPublicacion) {
        return resenas.listarPorPublicacion(idPublicacion);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ResenaItem crear(Principal principal, @Valid @RequestBody CrearResenaRequest request) {
        return resenas.crear(principal.getName(), request);
    }
}
