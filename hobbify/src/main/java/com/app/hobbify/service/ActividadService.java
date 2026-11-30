package com.app.hobbify.service;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.app.hobbify.model.EmpresaSeguidaItem;
import com.app.hobbify.model.NotificacionItem;
import com.app.hobbify.model.PublicacionDetalle;
import com.app.hobbify.repository.ActividadRepository;
import com.app.hobbify.repository.CuentaRepository;
import com.app.hobbify.repository.PublicacionRepository;

@Service
public class ActividadService {

    private final ActividadRepository actividad;
    private final PublicacionRepository publicaciones;
    private final CuentaRepository cuentas;

    ActividadService(ActividadRepository actividad, PublicacionRepository publicaciones, CuentaRepository cuentas) {
        this.actividad = actividad;
        this.publicaciones = publicaciones;
        this.cuentas = cuentas;
    }

    public List<PublicacionDetalle> listarFavoritos(String correo) {
        return publicaciones.listarFavoritas(buscarIdUsuario(correo));
    }

    public void agregarFavorito(String correo, long idPublicacion) {
        long idUsuario = buscarIdUsuario(correo);
        try {
            actividad.agregarFavorito(idUsuario, idPublicacion);
        } catch (DataAccessException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Publicación no encontrada");
        }
    }

    public void quitarFavorito(String correo, long idPublicacion) {
        actividad.quitarFavorito(buscarIdUsuario(correo), idPublicacion);
    }

    public List<EmpresaSeguidaItem> listarSeguidos(String correo) {
        return actividad.listarSeguidos(buscarIdUsuario(correo));
    }

    public void seguirEmpresa(String correo, long idEmpresa) {
        long idUsuario = buscarIdUsuario(correo);
        try {
            actividad.seguirEmpresa(idUsuario, idEmpresa);
        } catch (DataAccessException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Empresa no encontrada");
        }
    }

    public void dejarDeSeguirEmpresa(String correo, long idEmpresa) {
        actividad.dejarDeSeguirEmpresa(buscarIdUsuario(correo), idEmpresa);
    }

    public List<NotificacionItem> listarNotificaciones(String correo) {
        return actividad.listarNotificaciones(buscarIdUsuario(correo));
    }

    public void marcarNotificacionLeida(String correo, long idNotificacion) {
        if (!actividad.marcarNotificacionLeida(idNotificacion, buscarIdUsuario(correo))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Notificación no encontrada");
        }
    }

    private long buscarIdUsuario(String correo) {
        return cuentas.buscarPorCorreo(correo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cuenta no disponible"))
                .id();
    }
}
