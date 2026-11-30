package com.app.hobbify.controller;

import java.security.Principal;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.hobbify.model.ActualizarInteresesRequest;
import com.app.hobbify.model.CategoriaItem;
import com.app.hobbify.service.CategoriaService;

@RestController
@RequestMapping("/api/v1/categorias")
class CategoriaController {

    private final CategoriaService categorias;

    CategoriaController(CategoriaService categorias) {
        this.categorias = categorias;
    }

    @GetMapping
    List<CategoriaItem> listarTodas() {
        return categorias.listarTodas();
    }

    @GetMapping("/mis-intereses")
    List<CategoriaItem> misIntereses(Principal principal) {
        return categorias.listarMisIntereses(principal.getName());
    }

    @PutMapping("/mis-intereses")
    List<CategoriaItem> actualizarMisIntereses(Principal principal,
                                               @Valid @RequestBody ActualizarInteresesRequest request) {
        return categorias.actualizarMisIntereses(principal.getName(), request.categoriaIds());
    }
}
