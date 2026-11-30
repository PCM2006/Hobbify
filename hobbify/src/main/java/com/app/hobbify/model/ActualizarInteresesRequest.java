package com.app.hobbify.model;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record ActualizarInteresesRequest(@NotNull List<Long> categoriaIds) {}
