package com.app.hobbify.service;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.app.hobbify.model.CategoriaItem;
import com.app.hobbify.repository.CategoriaRepository;
import com.app.hobbify.repository.CuentaRepository;

@Service
public class CategoriaService {

    private final CategoriaRepository categorias;
    private final CuentaRepository cuentas;

    CategoriaService(CategoriaRepository categorias, CuentaRepository cuentas) {
        this.categorias = categorias;
        this.cuentas = cuentas;
    }

    public List<CategoriaItem> listarTodas() {
        return categorias.listarTodas();
    }

    public List<CategoriaItem> listarMisIntereses(String correo) {
        long idUsuario = buscarIdUsuario(correo);
        return categorias.listarPorUsuario(idUsuario);
    }

    @Transactional
    public List<CategoriaItem> actualizarMisIntereses(String correo, List<Long> categoriaIds) {
        long idUsuario = buscarIdUsuario(correo);
        try {
            categorias.reemplazarIntereses(idUsuario, categoriaIds);
        } catch (DataAccessException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Alguna categoría indicada no existe");
        }
        return categorias.listarPorUsuario(idUsuario);
    }

    private long buscarIdUsuario(String correo) {
        return cuentas.buscarPorCorreo(correo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cuenta no disponible"))
                .id();
    }
}
