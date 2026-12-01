package com.app.hobbify.service;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.app.hobbify.model.CrearPublicacionRequest;
import com.app.hobbify.model.PublicacionDetalle;
import com.app.hobbify.model.TipoCuenta;
import com.app.hobbify.repository.CuentaRepository;
import com.app.hobbify.repository.PublicacionRepository;

@Service
public class PublicacionService {

    private final PublicacionRepository publicaciones;
    private final CuentaRepository cuentas;

    PublicacionService(PublicacionRepository publicaciones, CuentaRepository cuentas) {
        this.publicaciones = publicaciones;
        this.cuentas = cuentas;
    }

    public List<PublicacionDetalle> listarPublicadas(String q, String tipo, Long categoriaId,
                                                     String precio, String ciudad, Boolean destacada) {
        return publicaciones.listarPublicadas(q, tipo, categoriaId, precio, ciudad, destacada);
    }

    public PublicacionDetalle buscarPorId(long idPublicacion) {
        return publicaciones.buscarPorId(idPublicacion)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Publicación no encontrada"));
    }

    public List<PublicacionDetalle> listarMias(String correo) {
        long idEmpresa = buscarIdEmpresa(correo);
        return publicaciones.listarPorEmpresa(idEmpresa);
    }

    @Transactional
    public PublicacionDetalle crear(String correo, CrearPublicacionRequest request) {
        long idEmpresa = buscarIdEmpresa(correo);
        try {
            long idCreada = publicaciones.crearPublicacion(idEmpresa, request);
            return buscarPorId(idCreada);
        } catch (DataAccessException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Datos inválidos para la publicación o su modalidad/ubicación");
        }
    }

    private long buscarIdEmpresa(String correo) {
        var cuenta = cuentas.buscarPorCorreo(correo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cuenta no disponible"));
        if (cuenta.tipo() != TipoCuenta.EMPRESA) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo las empresas pueden publicar");
        }
        return cuenta.id();
    }
}
