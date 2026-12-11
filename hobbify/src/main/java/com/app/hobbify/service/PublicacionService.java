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

    public PublicacionDetalle buscarPublicadaPorId(long id) {
        return publicaciones.buscarPublicadaPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Publicación no encontrada"));
    }

    public PublicacionDetalle buscarPropiaPorId(String correo, long id) {
        long empresa = buscarIdEmpresa(correo);
        return publicaciones.buscarPorId(id).filter(p -> p.idEmpresa() == empresa)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Publicación no encontrada"));
    }

    public List<PublicacionDetalle> listarMias(String correo) {
        long idEmpresa = buscarIdEmpresa(correo);
        return publicaciones.listarPorEmpresa(idEmpresa);
    }

    @Transactional
    public PublicacionDetalle crear(String correo, CrearPublicacionRequest request) {
        long idEmpresa = buscarIdEmpresa(correo);
        validarDatos(request, idEmpresa);
        try {
            long idCreada = publicaciones.crearPublicacion(idEmpresa, request);
            return buscarPorId(idCreada);
        } catch (DataAccessException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Datos inválidos para la publicación o su modalidad/ubicación");
        }
    }

    private void validarDatos(CrearPublicacionRequest r, long empresa) {
        if ("lugar".equals(r.tipo())) {
            exigir(r.ciudad() != null && !r.ciudad().isBlank(), "La ciudad es obligatoria para un lugar");
            exigir(r.direccion() != null && !r.direccion().isBlank(), "La dirección es obligatoria para un lugar");
        } else {
            exigir(r.inicioEn() != null, "La fecha y hora de inicio son obligatorias");
            exigir(r.finEn() == null || r.finEn().isAfter(r.inicioEn()), "El fin debe ser posterior al inicio");
            exigir(r.modalidad() != null, "La modalidad es obligatoria");
            boolean virtual = "virtual".equals(r.modalidad());
            boolean ubicacion = r.ubicacion() != null && !r.ubicacion().isBlank();
            exigir(virtual ? r.idLugar() == null && !ubicacion : (r.idLugar() != null) != ubicacion,
                    "Selecciona un lugar o una ubicación para la modalidad presencial o híbrida");
            exigir("presencial".equals(r.modalidad()) || (r.enlaceEnLinea() != null && !r.enlaceEnLinea().isBlank()),
                    "El enlace en línea es obligatorio en modalidad virtual o híbrida");
            if (r.idLugar() != null) {
                exigir(publicaciones.buscarPorId(r.idLugar())
                        .filter(p -> "lugar".equals(p.tipo()) && p.idEmpresa() == empresa).isPresent(),
                        "El lugar debe pertenecer a tu empresa");
            }
        }
    }

    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }

    private long buscarIdEmpresa(String correo) {
        var cuenta = cuentas.buscarPorCorreo(correo).filter(com.app.hobbify.model.Cuenta::activa)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cuenta no disponible"));
        if (cuenta.tipo() != TipoCuenta.EMPRESA) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo las empresas pueden publicar");
        }
        return cuenta.id();
    }
}
