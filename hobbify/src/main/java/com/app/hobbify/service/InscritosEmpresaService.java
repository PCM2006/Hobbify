package com.app.hobbify.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.app.hobbify.model.InscripcionReporte;
import com.app.hobbify.model.InscritoEmpresaItem;
import com.app.hobbify.model.TipoCuenta;
import com.app.hobbify.repository.InscritosEmpresaRepository;

@Service
public class InscritosEmpresaService {

    private final CuentaService cuentas;
    private final InscritosEmpresaRepository inscritos;

    InscritosEmpresaService(CuentaService cuentas, InscritosEmpresaRepository inscritos) {
        this.cuentas = cuentas;
        this.inscritos = inscritos;
    }

    public List<InscritoEmpresaItem> listar(String correo, long idPublicacion) {
        return listarParaReporte(correo, idPublicacion).stream()
                .map(InscripcionReporte::inscrito)
                .toList();
    }

    public List<InscripcionReporte> listarParaReporte(String correo, long idPublicacion) {
        return inscritos.listarPorPublicacion(idEmpresaActiva(correo), idPublicacion)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Publicación no encontrada"));
    }

    public List<InscripcionReporte> listarParaReporte(String correo) {
        return inscritos.listarPorEmpresa(idEmpresaActiva(correo));
    }

    private long idEmpresaActiva(String correo) {
        var cuenta = cuentas.cuentaActiva(correo);
        if (cuenta.tipo() != TipoCuenta.EMPRESA) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El listado está reservado a la empresa organizadora");
        }

        return cuenta.id();
    }
}
