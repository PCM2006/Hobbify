package com.app.hobbify.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.ZoneId;
import java.util.List;

import org.apache.poi.ss.SpreadsheetVersion;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Service;

import com.app.hobbify.model.InscripcionReporte;

@Service
public class ExportacionInscritosService {

    private static final ZoneId HORA_BOLIVIA = ZoneId.of("America/La_Paz");
    private static final List<String> ENCABEZADOS = List.of("Publicación", "Nombre", "Correo", "Fecha de inscripción", "Estado");
    private static final int[] ANCHOS = {42, 32, 38, 24, 20};
    private static final int MAX_FILAS = SpreadsheetVersion.EXCEL2007.getMaxRows();

    public byte[] generar(List<InscripcionReporte> inscripciones) {
        try (var libro = new SXSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            var encabezado = estiloEncabezado(libro);
            var fecha = libro.createCellStyle();
            fecha.setDataFormat(libro.createDataFormat().getFormat("dd/mm/yyyy hh:mm:ss"));

            int numeroHoja = 1;
            Sheet hoja = crearHoja(libro, encabezado, numeroHoja);
            int indiceFila = 1;
            for (var inscripcion : inscripciones) {
                if (indiceFila == MAX_FILAS) {
                    hoja.setAutoFilter(new CellRangeAddress(0, indiceFila - 1, 0, ENCABEZADOS.size() - 1));
                    hoja = crearHoja(libro, encabezado, ++numeroHoja);
                    indiceFila = 1;
                }
                var fila = hoja.createRow(indiceFila++);
                var inscrito = inscripcion.inscrito();
                fila.createCell(0).setCellValue(inscripcion.publicacion());
                fila.createCell(1).setCellValue(inscrito.nombre());
                fila.createCell(2).setCellValue(inscrito.correo());
                var celdaFecha = fila.createCell(3);
                celdaFecha.setCellValue(inscrito.creadaEn().atZoneSameInstant(HORA_BOLIVIA).toLocalDateTime());
                celdaFecha.setCellStyle(fecha);
                fila.createCell(4).setCellValue(inscrito.estado());
            }
            hoja.setAutoFilter(new CellRangeAddress(0, indiceFila - 1, 0, ENCABEZADOS.size() - 1));
            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo generar el Excel de inscritos", ex);
        }
    }

    private CellStyle estiloEncabezado(SXSSFWorkbook libro) {
        var fuente = libro.createFont();
        fuente.setBold(true);
        fuente.setColor(IndexedColors.WHITE.getIndex());
        var estilo = libro.createCellStyle();
        estilo.setFont(fuente);
        estilo.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return estilo;
    }

    private Sheet crearHoja(SXSSFWorkbook libro, CellStyle estilo, int numeroHoja) {
        var hoja = libro.createSheet(numeroHoja == 1 ? "Inscripciones" : "Inscripciones " + numeroHoja);
        hoja.createFreezePane(0, 1);
        var encabezado = hoja.createRow(0);
        for (int columna = 0; columna < ENCABEZADOS.size(); columna++) {
            hoja.setColumnWidth(columna, ANCHOS[columna] * 256);
            var celda = encabezado.createCell(columna);
            celda.setCellValue(ENCABEZADOS.get(columna));
            celda.setCellStyle(estilo);
        }
        return hoja;
    }
}
