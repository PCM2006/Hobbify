package com.app.hobbify.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import org.springframework.stereotype.Service;
import com.app.hobbify.repository.CuentaRepository;
import com.app.hobbify.repository.VisitaRepository;

@Service
public class VisitaService {
    private final CuentaRepository cuentas;
    private final VisitaRepository visitas;

    VisitaService(CuentaRepository cuentas, VisitaRepository visitas) {
        this.cuentas = cuentas;
        this.visitas = visitas;
    }

    public void registrar(long publicacion, String correo, String sesion) {
        Long usuario = correo == null ? null : cuentas.buscarPorCorreo(correo)
                .filter(com.app.hobbify.model.Cuenta::activa).map(com.app.hobbify.model.Cuenta::id).orElse(null);
        visitas.registrar(publicacion, usuario, usuario == null ? hash(sesion) : null);
    }

    private static String hash(String sesion) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(sesion.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
