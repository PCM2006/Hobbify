package com.app.hobbify.service;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.app.hobbify.model.CrearResenaRequest;
import com.app.hobbify.model.ResenaItem;
import com.app.hobbify.repository.CuentaRepository;
import com.app.hobbify.repository.ResenaRepository;

@Service
public class ResenaService {

    private final ResenaRepository resenas;
    private final CuentaRepository cuentas;

    ResenaService(ResenaRepository resenas, CuentaRepository cuentas) {
        this.resenas = resenas;
        this.cuentas = cuentas;
    }

    public List<ResenaItem> listarPorPublicacion(long idPublicacion) {
        return resenas.listarPorPublicacion(idPublicacion);
    }

    public ResenaItem crear(String correo, CrearResenaRequest request) {
        long idUsuario = cuentas.buscarPorCorreo(correo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cuenta no disponible"))
                .id();
        if (!resenas.inscripcionPerteneceAUsuario(request.idInscripcion(), idUsuario)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La inscripción no pertenece a tu cuenta");
        }
        try {
            return resenas.crear(request.idInscripcion(), request.puntuacion(), request.comentario());
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya publicaste una reseña para esta inscripción");
        } catch (DataAccessException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo puedes reseñar inscripciones confirmadas");
        }
    }
}
