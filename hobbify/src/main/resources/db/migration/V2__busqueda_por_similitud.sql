-- Coincidencias aproximadas en títulos, empresas y etiquetas existentes.
CREATE EXTENSION IF NOT EXISTS pg_trgm WITH SCHEMA public;

CREATE INDEX publicaciones_titulo_busqueda_idx
    ON public.publicaciones USING gin (titulo public.gin_trgm_ops)
    WHERE estado = 'publicada';
CREATE INDEX categorias_nombre_busqueda_idx
    ON public.categorias USING gin (nombre public.gin_trgm_ops);
