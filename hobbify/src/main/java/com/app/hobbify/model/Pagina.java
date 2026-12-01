package com.app.hobbify.model;

import java.util.List;

public record Pagina<T>(List<T> content, int page, int size, long totalElements,
                        long totalPages, boolean first, boolean last) {

    public static <T> Pagina<T> de(List<T> contenido, int pagina, int tamano, long total) {
        long paginas = total / tamano + (total % tamano == 0 ? 0 : 1);
        return new Pagina<>(contenido, pagina, tamano, total, paginas,
                pagina == 0, (long) pagina + 1 >= paginas);
    }
}
