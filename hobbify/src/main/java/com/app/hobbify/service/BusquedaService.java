package com.app.hobbify.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.app.hobbify.model.BusquedaRequest;
import com.app.hobbify.model.Pagina;
import com.app.hobbify.model.PublicacionDetalle;
import com.app.hobbify.repository.PublicacionRepository;

@Service
public class BusquedaService {

    private final PublicacionRepository publicaciones;

    BusquedaService(PublicacionRepository publicaciones) {
        this.publicaciones = publicaciones;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Pagina<PublicacionDetalle> buscar(BusquedaRequest filtros) {
        return publicaciones.buscar(filtros);
    }
}
