package com.app.hobbify.model;

import java.time.OffsetDateTime;

public record InscritoEmpresaItem(long idInscripcion, String nombre, String correo,
                                  OffsetDateTime creadaEn, String estado) {}
