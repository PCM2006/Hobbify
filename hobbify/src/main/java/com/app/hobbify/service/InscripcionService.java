package com.app.hobbify.service;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.app.hobbify.model.InscripcionItem;
import com.app.hobbify.repository.CuentaRepository;
import com.app.hobbify.repository.InscripcionRepository;

@Service
public class InscripcionService {

    private final InscripcionRepository inscripciones;
    private final CuentaRepository cuentas;

    InscripcionService(InscripcionRepository inscripciones, CuentaRepository cuentas) {
        this.inscripciones = inscripciones;
        this.cuentas = cuentas;
    }

    public List<InscripcionItem> listarMias(String correo) {
        return inscripciones.listarPorUsuario(buscarIdUsuario(correo));
    }

    public InscripcionItem inscribirse(String correo, long idPublicacion) {
        long idUsuario = buscarIdUsuario(correo);
        if (inscripciones.esPublicacionPropia(idUsuario, idPublicacion)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No puedes inscribirte en tu propia publicación");
        }
        try {
            long idCreada = inscripciones.crear(idUsuario, idPublicacion);
            return inscripciones.buscarPorId(idCreada)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inscripción no encontrada"));
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás inscrito en esta publicación");
        } catch (DataAccessException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No se pudo completar la inscripción (publicación cerrada, sin cupos o inexistente)");
        }
    }

    public void cancelar(String correo, long idInscripcion) {
        long idUsuario = buscarIdUsuario(correo);
        if (!inscripciones.cancelar(idInscripcion, idUsuario)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Inscripción no encontrada");
        }
    }

    private long buscarIdUsuario(String correo) {
        return cuentas.buscarPorCorreo(correo).filter(com.app.hobbify.model.Cuenta::activa)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cuenta no disponible"))
                .id();
    }
}
