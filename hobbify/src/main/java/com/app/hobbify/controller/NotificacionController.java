package com.app.hobbify.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.app.hobbify.model.NotificacionItem;
import com.app.hobbify.service.ActividadService;

@RestController
@RequestMapping("/api/v1/notificaciones")
class NotificacionController {

    private final ActividadService actividad;

    NotificacionController(ActividadService actividad) {
        this.actividad = actividad;
    }

    @GetMapping
    List<NotificacionItem> listar(Principal principal) {
        return actividad.listarNotificaciones(principal.getName());
    }

    @PutMapping("/{id:[0-9]+}/leer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void marcarLeida(Principal principal, @PathVariable long id) {
        actividad.marcarNotificacionLeida(principal.getName(), id);
    }
}
