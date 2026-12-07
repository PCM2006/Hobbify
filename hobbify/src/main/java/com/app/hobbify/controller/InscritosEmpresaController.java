package com.app.hobbify.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.hobbify.model.InscritoEmpresaItem;
import com.app.hobbify.service.ExportacionInscritosService;
import com.app.hobbify.service.InscritosEmpresaService;

@RestController
@RequestMapping("/api/v1/empresas/me/publicaciones")
class InscritosEmpresaController {

    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final InscritosEmpresaService inscritos;
    private final ExportacionInscritosService excel;

    InscritosEmpresaController(InscritosEmpresaService inscritos, ExportacionInscritosService excel) {
        this.inscritos = inscritos;
        this.excel = excel;
    }

    @GetMapping("/{id:[0-9]+}/inscritos")
    List<InscritoEmpresaItem> listar(Principal principal, @PathVariable long id) {
        return inscritos.listar(principal.getName(), id);
    }

    @GetMapping("/{id:[0-9]+}/inscritos.xlsx")
    ResponseEntity<byte[]> exportarPorPublicacion(Principal principal, @PathVariable long id) {
        return descargar("inscritos-publicacion-" + id + ".xlsx",
                excel.generar(inscritos.listarParaReporte(principal.getName(), id)));
    }

    @GetMapping("/inscritos.xlsx")
    ResponseEntity<byte[]> exportarConsolidado(Principal principal) {
        return descargar("inscritos-empresa.xlsx", excel.generar(inscritos.listarParaReporte(principal.getName())));
    }

    private ResponseEntity<byte[]> descargar(String nombre, byte[] archivo) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(XLSX))
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nombre).build().toString())
                .body(archivo);
    }
}
