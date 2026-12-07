-- Datos de prueba para Hobbify. Ejecutar después de aplicar el esquema con Flyway.
-- Ejecutar el archivo completo en una sola sesión.
BEGIN;

SET LOCAL search_path TO pg_catalog, public;

DO $seed$
DECLARE
    v_lucia bigint;
    v_mateo bigint;
    v_valeria bigint;
    v_barro_vivo bigint;
    v_lente_sur bigint;
    v_arte bigint;
    v_fotografia bigint;
    v_ceramica bigint;
    v_fotografia_urbana bigint;
    v_estudio bigint;
    v_torno bigint;
    v_esmaltado bigint;
    v_charla bigint;
    v_inscripcion_esmaltado bigint;
    v_inscripcion_torno bigint;
    v_inscripcion_charla bigint;
    v_suscripcion_barro_vivo bigint;
BEGIN
    -- Los IDs generados se reutilizan en las claves foráneas de los datos de prueba.
    -- Los hashes de ejemplo deben reemplazarse por hashes BCrypt válidos para iniciar sesión.
    INSERT INTO public.usuarios (
        nombre, apellido, correo, contrasena_hash, telefono, fecha_nacimiento, ciudad, estado
    )
    VALUES
        (
            'Lucía', 'Fernández', 'lucia@hobbify.test',
            '$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234', '+59170000001', '1998-04-12',
            'Cochabamba', 'activo'
        )
    RETURNING id_usuario INTO v_lucia;

    INSERT INTO public.usuarios (
        nombre, apellido, correo, contrasena_hash, telefono, fecha_nacimiento, ciudad, estado
    )
    VALUES
        (
            'Mateo', 'Rojas', 'mateo@hobbify.test',
            '$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234', '+59170000002', '1995-09-23',
            'La Paz', 'activo'
        )
    RETURNING id_usuario INTO v_mateo;

    INSERT INTO public.usuarios (
        nombre, apellido, correo, contrasena_hash, telefono, fecha_nacimiento, ciudad, estado
    )
    VALUES
        (
            'Valeria', 'Gutiérrez', 'valeria@hobbify.test',
            '$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234', '+59170000003', '2000-01-15',
            'Santa Cruz', 'activo'
        )
    RETURNING id_usuario INTO v_valeria;

    INSERT INTO public.usuarios (
        nombre, apellido, correo, contrasena_hash, telefono, fecha_nacimiento, ciudad, estado
    )
    VALUES
        (
            'Taller', 'Barro Vivo', 'contacto@barrovivo.test',
            '$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234', '+59170000004', NULL,
            'Cochabamba', 'activo'
        )
    RETURNING id_usuario INTO v_barro_vivo;

    INSERT INTO public.usuarios (
        nombre, apellido, correo, contrasena_hash, telefono, fecha_nacimiento, ciudad, estado
    )
    VALUES
        (
            'Club', 'Lente Sur', 'hola@lentesur.test',
            '$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234', '+59170000005', NULL, 'La Paz',
            'activo'
        )
    RETURNING id_usuario INTO v_lente_sur;

    INSERT INTO public.empresas (
        id_usuario, nombre_comercial, descripcion, nit, color_principal, correo_publico, telefono_publico,
        sitio_web, instagram_url, whatsapp, verificada, proveedor_pasarela, cuenta_pasarela_ref
    )
    VALUES
        (
            v_barro_vivo, 'Taller Barro Vivo',
            'Espacio creativo dedicado a cerámica artesanal, torno y modelado en arcilla.', '1020304050',
            '#D97706', 'info@barrovivo.test', '+59144000004', 'https://barrovivo.test',
            'https://instagram.com/barrovivo', '+59170000004', true, 'stripe', 'acct_hobbify_barrovivo_04'
        ),
        (
            v_lente_sur, 'Club Lente Sur',
            'Comunidad y estudio de fotografía analógica y digital para todos los niveles.', '2030405060',
            '#2563EB', 'info@lentesur.test', '+59122000005', 'https://lentesur.test',
            'https://instagram.com/lentesur', '+59170000005', true, 'stripe', 'acct_hobbify_lentesur_05'
        );

    INSERT INTO public.categorias (id_padre, nombre, descripcion, icono)
    VALUES
        (NULL, 'arte y manualidades', 'Actividades creativas, pintura, escultura y cerámica', 'palette')
    RETURNING id_categoria INTO v_arte;

    INSERT INTO public.categorias (id_padre, nombre, descripcion, icono)
    VALUES
        (NULL, 'fotografía y video', 'Cursos, salidas fotográficas y edición visual', 'camera')
    RETURNING id_categoria INTO v_fotografia;

    INSERT INTO public.categorias (id_padre, nombre, descripcion, icono)
    VALUES
        (v_arte, 'cerámica', 'Torno, esmaltado y modelado en barro', 'sparkles')
    RETURNING id_categoria INTO v_ceramica;

    INSERT INTO public.categorias (id_padre, nombre, descripcion, icono)
    VALUES
        (v_fotografia, 'fotografía urbana', 'Composición y captura en exteriores', 'aperture')
    RETURNING id_categoria INTO v_fotografia_urbana;

    -- Las publicaciones y sus detalles se insertan en la misma transacción.
    INSERT INTO public.publicaciones (
        id_empresa, tipo, titulo, descripcion, destacada, estado, inscripcion, cupo_maximo, precio, moneda,
        publicada_en
    )
    VALUES
        (
            v_barro_vivo, 'lugar', 'Estudio Barro Vivo - Sede Cala Cala',
            'Taller equipado con 8 tornos eléctricos, horno de alta temperatura y área de esmaltado.', true,
            'publicada', 'no_aplica', NULL, 0.00, 'BOB', now()
        )
    RETURNING id_publicacion INTO v_estudio;

    INSERT INTO public.publicaciones (
        id_empresa, tipo, titulo, descripcion, destacada, estado, inscripcion, cupo_maximo, precio, moneda,
        publicada_en
    )
    VALUES
        (
            v_barro_vivo, 'taller', 'Iniciación al Torno Alfarero',
            'Aprende a centrar la arcilla y crear tus primeras piezas utilitarias en 4 sesiones.', true,
            'publicada', 'abierta', 12, 120.00, 'BOB', now()
        )
    RETURNING id_publicacion INTO v_torno;

    INSERT INTO public.publicaciones (
        id_empresa, tipo, titulo, descripcion, destacada, estado, inscripcion, cupo_maximo, precio, moneda,
        publicada_en
    )
    VALUES
        (
            v_barro_vivo, 'taller', 'Diseño y Esmaltado de Piezas (Online)',
            'Teoría del color en esmaltes cerámicos y técnicas de acabado desde casa.', false, 'publicada',
            'abierta', 25, 0.00, 'BOB', now()
        )
    RETURNING id_publicacion INTO v_esmaltado;

    INSERT INTO public.publicaciones (
        id_empresa, tipo, titulo, descripcion, destacada, estado, inscripcion, cupo_maximo, precio, moneda,
        publicada_en
    )
    VALUES
        (
            v_lente_sur, 'charla', 'Narrativa Visual en Fotografía Urbana',
            'Charla práctica sobre luz natural, encuadre y cómo contar historias en la calle.', true,
            'publicada', 'abierta', 40, 50.00, 'BOB', now()
        )
    RETURNING id_publicacion INTO v_charla;

    INSERT INTO public.lugares (
        id_publicacion, ciudad, direccion, zona, latitud, longitud, capacidad, horario
    )
    VALUES
        (
            v_estudio, 'Cochabamba', 'Av. Simón López #1240', 'Cala Cala', -17.372500, -66.165200, 20,
            'Lun-Sáb 09:00 a 19:00'
        );

    INSERT INTO public.talleres (
        id_publicacion, id_lugar, inicio_en, fin_en, modalidad, ubicacion, enlace_en_linea, nivel
    )
    VALUES
        (
            v_torno, v_estudio, now() + interval '7 days', now() + interval '7 days 3 hours', 'presencial',
            NULL, NULL, 'Principiante'
        ),
        (
            v_esmaltado, NULL, now() + interval '10 days', now() + interval '10 days 2 hours', 'virtual',
            NULL, 'https://meet.hobbify.test/esmaltado-online', 'Intermedio'
        );

    INSERT INTO public.charlas (
        id_publicacion, id_lugar, inicio_en, fin_en, modalidad, ubicacion, enlace_en_linea, ponente
    )
    VALUES
        (
            v_charla, NULL, now() + interval '14 days', now() + interval '14 days 2 hours', 'hibrida',
            'Auditorio Lente Sur, Sopocachi #450', 'https://meet.hobbify.test/charla-urbana',
            'Sofía Mendoza'
        );

    INSERT INTO public.publicacion_categoria (id_publicacion, id_categoria)
    VALUES
        (v_estudio, v_ceramica),
        (v_torno, v_ceramica),
        (v_esmaltado, v_arte),
        (v_charla, v_fotografia_urbana);

    INSERT INTO public.usuario_categoria (id_usuario, id_categoria)
    VALUES
        (v_lucia, v_ceramica),
        (v_lucia, v_fotografia_urbana),
        (v_mateo, v_fotografia),
        (v_valeria, v_arte);

    INSERT INTO public.seguidos (id_usuario, id_empresa)
    VALUES
        (v_lucia, v_barro_vivo),
        (v_lucia, v_lente_sur),
        (v_mateo, v_barro_vivo);

    INSERT INTO public.favoritos (id_usuario, id_publicacion)
    VALUES
        (v_lucia, v_torno),
        (v_mateo, v_charla),
        (v_valeria, v_estudio);

    INSERT INTO public.visitas_publicacion (id_publicacion, id_usuario, sesion_hash)
    VALUES
        (v_torno, v_lucia, NULL),
        (v_charla, NULL, repeat('a', 64));

    -- El trigger confirma la inscripción gratuita y deja pendientes las dos de pago.
    INSERT INTO public.inscripciones (id_usuario, id_publicacion, importe_acordado, moneda)
    VALUES
        (v_lucia, v_esmaltado, 0.00, 'BOB')
    RETURNING id_inscripcion INTO v_inscripcion_esmaltado;

    INSERT INTO public.inscripciones (id_usuario, id_publicacion, importe_acordado, moneda)
    VALUES
        (v_mateo, v_torno, 120.00, 'BOB')
    RETURNING id_inscripcion INTO v_inscripcion_torno;

    INSERT INTO public.inscripciones (id_usuario, id_publicacion, importe_acordado, moneda)
    VALUES
        (v_valeria, v_charla, 50.00, 'BOB')
    RETURNING id_inscripcion INTO v_inscripcion_charla;

    INSERT INTO public.suscripciones (
        id_empresa, plan, fecha_inicio, fecha_fin, importe_acordado, moneda, estado
    )
    VALUES
        (v_barro_vivo, 'pro_mensual', CURRENT_DATE, CURRENT_DATE + 30, 199.00, 'BOB', 'pendiente')
    RETURNING id_suscripcion INTO v_suscripcion_barro_vivo;

    INSERT INTO public.suscripciones (
        id_empresa, plan, fecha_inicio, fecha_fin, importe_acordado, moneda, estado
    )
    VALUES
        (v_lente_sur, 'basico_mensual', CURRENT_DATE, CURRENT_DATE + 30, 99.00, 'BOB', 'pendiente');

    -- Los cobros aprobados confirman la inscripción al torno y activan la suscripción de Barro Vivo.
    INSERT INTO public.pagos (
        id_inscripcion, id_suscripcion, proveedor, cuenta_pasarela_ref, referencia_externa, monto, moneda,
        comision, metodo, estado, pagado_en
    )
    VALUES
        (
            v_inscripcion_torno, NULL, 'stripe', 'acct_hobbify_barrovivo_04', 'pi_seed_insc_002', 120.00,
            'BOB', 4.50, 'tarjeta', 'aprobado', now()
        ),
        (
            v_inscripcion_charla, NULL, 'stripe', 'acct_hobbify_lentesur_05', 'pi_seed_insc_003', 50.00,
            'BOB', 2.00, 'qr', 'pendiente', NULL
        ),
        (
            NULL, v_suscripcion_barro_vivo, 'stripe', 'acct_hobbify_barrovivo_04', 'pi_seed_susc_001',
            199.00, 'BOB', 7.00, 'tarjeta', 'aprobado', now()
        );

    UPDATE public.inscripciones
    SET codigo_qr = 'QR-HOBBIFY-002'
    WHERE id_inscripcion = v_inscripcion_torno;

    INSERT INTO public.resenas (id_inscripcion, puntuacion, comentario)
    VALUES
        (v_inscripcion_esmaltado, 5, 'Muy buena explicación sobre tipos de esmaltes, súper recomendado.'),
        (v_inscripcion_torno, 4, 'Excelente taller presencial y los tornos están en muy buen estado.');

    INSERT INTO public.notificaciones (id_usuario, id_publicacion, titulo, mensaje, leida)
    VALUES
        (
            v_lucia, v_esmaltado, 'Inscripción confirmada',
            'Tu inscripción al taller de esmaltado online fue confirmada.', false
        ),
        (
            v_mateo, v_torno, 'Pago aprobado',
            'Recibimos tu pago para Iniciación al Torno Alfarero. Ya tienes tu QR disponible.', true
        );
END;
$seed$;

COMMIT;
