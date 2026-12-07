-- Completa el catálogo de desarrollo hasta 20 planes publicados.
-- Requiere las empresas y categorías de demostración ya cargadas en la base.
-- Conserva los registros existentes.
-- Se puede ejecutar más de una vez: nunca agrega más de 20 planes al catálogo.
BEGIN;

DO $$
DECLARE
    evento record;
    empresa_id bigint;
    categoria_id bigint;
    padre_id bigint;
    publicacion_id bigint;
    cantidad integer;
BEGIN
    -- Serializar ejecuciones de este seeder y evitar altas simultáneas durante el conteo.
    LOCK TABLE public.publicaciones IN SHARE ROW EXCLUSIVE MODE;
    SELECT count(*) INTO cantidad FROM public.publicaciones WHERE estado = 'publicada';
    IF cantidad >= 20 THEN
        RAISE NOTICE 'El catálogo ya tiene % planes publicados; no se modifica.', cantidad;
        RETURN;
    END IF;

    FOR evento IN
        SELECT * FROM (VALUES
            (1, 'Arcilla entre amigos', 'taller', 'Taller Barro Vivo', 'cerámica', 80, 'presencial', 'Cochabamba'),
            (2, 'Texturas y formas de la naturaleza', 'taller', 'Taller Barro Vivo', 'cerámica', 0, 'virtual', NULL),
            (3, 'Construye tu primera taza', 'taller', 'Taller Barro Vivo', 'cerámica', 95, 'presencial', 'La Paz'),
            (4, 'Colores que cuentan historias', 'charla', 'Taller Barro Vivo', 'cerámica', 0, 'virtual', NULL),
            (5, 'Modelado de figuras decorativas', 'taller', 'Taller Barro Vivo', 'cerámica', 110, 'presencial', 'Santa Cruz'),
            (6, 'Del barro al horno', 'charla', 'Taller Barro Vivo', 'cerámica', 30, 'hibrida', 'Cochabamba'),
            (7, 'Vajilla artesanal para tu hogar', 'taller', 'Taller Barro Vivo', 'cerámica', 150, 'presencial', 'Cochabamba'),
            (8, 'Manos creativas: piezas con identidad', 'taller', 'Taller Barro Vivo', 'cerámica', 0, 'virtual', NULL),
            (9, 'Retratos con luz natural', 'taller', 'Club Lente Sur', 'fotografía urbana', 60, 'presencial', 'La Paz'),
            (10, 'Historias de mi barrio', 'charla', 'Club Lente Sur', 'fotografía urbana', 0, 'virtual', NULL),
            (11, 'Paseo de composición y encuadre', 'taller', 'Club Lente Sur', 'fotografía urbana', 45, 'presencial', 'Santa Cruz'),
            (12, 'La ciudad después del atardecer', 'taller', 'Club Lente Sur', 'fotografía urbana', 70, 'presencial', 'La Paz'),
            (13, 'Miradas cotidianas con el celular', 'charla', 'Club Lente Sur', 'fotografía urbana', 0, 'virtual', NULL),
            (14, 'Edición de imágenes desde cero', 'taller', 'Club Lente Sur', 'fotografía urbana', 90, 'virtual', NULL),
            (15, 'Encuentro de creadores visuales', 'charla', 'Club Lente Sur', 'fotografía urbana', 0, 'hibrida', 'Cochabamba'),
            (16, 'Exposición: rincones de Bolivia', 'charla', 'Club Lente Sur', 'fotografía urbana', 25, 'presencial', 'Santa Cruz')
        ) AS datos(orden, titulo, tipo, empresa, etiqueta, precio, modalidad, ciudad)
        ORDER BY orden
    LOOP
        EXIT WHEN cantidad >= 20;
        SELECT id_usuario INTO empresa_id FROM public.empresas WHERE nombre_comercial = evento.empresa;
        SELECT id_categoria, id_padre INTO categoria_id, padre_id
        FROM public.categorias WHERE nombre = evento.etiqueta;
        IF empresa_id IS NULL OR categoria_id IS NULL THEN
            RAISE EXCEPTION 'Faltan datos de demostración: empresa % o etiqueta %',
                evento.empresa, evento.etiqueta;
        END IF;
        IF EXISTS (SELECT 1 FROM public.publicaciones
                   WHERE id_empresa = empresa_id AND titulo = evento.titulo) THEN
            CONTINUE;
        END IF;

        INSERT INTO public.publicaciones
            (id_empresa, tipo, titulo, descripcion, estado, inscripcion, cupo_maximo,
             precio, moneda, publicada_en, destacada)
        VALUES
            (empresa_id, evento.tipo, evento.titulo,
             'Comparte una experiencia de ' || evento.etiqueta || ' con ' || evento.empresa || '. Materiales y acompañamiento incluidos.',
             'publicada', 'abierta', 24, evento.precio, 'BOB',
             now() - evento.orden * interval '1 minute', evento.orden IN (1, 9, 15))
        RETURNING id_publicacion INTO publicacion_id;

        IF evento.tipo = 'taller' THEN
            INSERT INTO public.talleres
                (id_publicacion, inicio_en, fin_en, modalidad, ubicacion, enlace_en_linea, nivel)
            VALUES
                (publicacion_id, now() + evento.orden * interval '1 day',
                 now() + evento.orden * interval '1 day' + interval '2 hours', evento.modalidad,
                 CASE WHEN evento.modalidad <> 'virtual' THEN evento.empresa || ', ' || evento.ciudad END,
                 CASE WHEN evento.modalidad <> 'presencial' THEN 'https://example.com/sala-demo-' || evento.orden END,
                 'Principiante');
        ELSE
            INSERT INTO public.charlas
                (id_publicacion, inicio_en, fin_en, modalidad, ubicacion, enlace_en_linea, ponente)
            VALUES
                (publicacion_id, now() + evento.orden * interval '1 day',
                 now() + evento.orden * interval '1 day' + interval '90 minutes', evento.modalidad,
                 CASE WHEN evento.modalidad <> 'virtual' THEN evento.empresa || ', ' || evento.ciudad END,
                 CASE WHEN evento.modalidad <> 'presencial' THEN 'https://example.com/sala-demo-' || evento.orden END,
                 CASE WHEN evento.empresa = 'Club Lente Sur' THEN 'Sofía Mendoza' ELSE 'Equipo Barro Vivo' END);
        END IF;

        INSERT INTO public.publicacion_categoria VALUES (publicacion_id, categoria_id);
        IF padre_id IS NOT NULL THEN
            INSERT INTO public.publicacion_categoria VALUES (publicacion_id, padre_id);
        END IF;
        cantidad := cantidad + 1;
    END LOOP;
    IF cantidad <> 20 THEN
        RAISE EXCEPTION 'No se pudo completar el catálogo: hay % planes publicados.', cantidad;
    END IF;
    RAISE NOTICE 'Catálogo listo: % planes publicados.', cantidad;
END;
$$;

COMMIT;
