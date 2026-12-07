-- ============================================================================
-- SEEDER DE DESARROLLO PARA HOBBIFY (17 tablas)
-- Ejecutar DESPUÉS de que Flyway haya creado el esquema en la base `hobbify`.
-- ============================================================================

BEGIN;

SET LOCAL search_path TO pg_catalog, public;

-- 1. USUARIOS (3 usuarios personales + 2 cuentas de empresa)
-- El UPDATE posterior asigna el hash BCrypt(12) proporcionado a las cinco cuentas de prueba.
INSERT INTO public.usuarios (
    id_usuario, nombre, apellido, correo, contrasena_hash, telefono, fecha_nacimiento, ciudad, estado
) VALUES
    (1, 'Lucía', 'Fernández', 'lucia@hobbify.test', '$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234', '+59170000001', '1998-04-12', 'Cochabamba', 'activo'),
    (2, 'Mateo', 'Rojas', 'mateo@hobbify.test', '$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234', '+59170000002', '1995-09-23', 'La Paz', 'activo'),
    (3, 'Valeria', 'Gutiérrez', 'valeria@hobbify.test', '$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234', '+59170000003', '2000-01-15', 'Santa Cruz', 'activo'),
    (4, 'Taller', 'Barro Vivo', 'contacto@barrovivo.test', '$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234', '+59170000004', NULL, 'Cochabamba', 'activo'),
    (5, 'Club', 'Lente Sur', 'hola@lentesur.test', '$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234', '+59170000005', NULL, 'La Paz', 'activo');

-- Contraseña de las cuentas de prueba.
UPDATE public.usuarios
SET contrasena_hash = '$2a$12$tbIcTrARXwVLJDyBetq6Be87qxQn5StpPjZOBgB5Sb6ZqJepsddYC'
WHERE correo IN (
    'lucia@hobbify.test',
    'mateo@hobbify.test',
    'valeria@hobbify.test',
    'contacto@barrovivo.test',
    'hola@lentesur.test'
);

-- 2. EMPRESAS (asociadas a los usuarios 4 y 5)
INSERT INTO public.empresas (
    id_usuario, nombre_comercial, descripcion, nit, color_principal,
    correo_publico, telefono_publico, sitio_web, instagram_url, whatsapp,
    verificada, proveedor_pasarela, cuenta_pasarela_ref
) VALUES
    (
        4, 'Taller Barro Vivo',
        'Espacio creativo dedicado a cerámica artesanal, torno y modelado en arcilla.',
        '1020304050', '#D97706',
        'info@barrovivo.test', '+59144000004', 'https://barrovivo.test',
        'https://instagram.com/barrovivo', '+59170000004',
        true, 'stripe', 'acct_hobbify_barrovivo_04'
    ),
    (
        5, 'Club Lente Sur',
        'Comunidad y estudio de fotografía analógica y digital para todos los niveles.',
        '2030405060', '#2563EB',
        'info@lentesur.test', '+59122000005', 'https://lentesur.test',
        'https://instagram.com/lentesur', '+59170000005',
        true, 'stripe', 'acct_hobbify_lentesur_05'
    );

-- 3. CATEGORÍAS (jerárquicas: 2 principales y 2 subcategorías)
INSERT INTO public.categorias (id_categoria, id_padre, nombre, descripcion, icono) VALUES
    (1, NULL, 'arte y manualidades', 'Actividades creativas, pintura, escultura y cerámica', 'palette'),
    (2, NULL, 'fotografía y video', 'Cursos, salidas fotográficas y edición visual', 'camera'),
    (3, 1, 'cerámica', 'Torno, esmaltado y modelado en barro', 'sparkles'),
    (4, 2, 'fotografía urbana', 'Composición y captura en exteriores', 'aperture');

-- 4. PUBLICACIONES + 5. LUGARES + 6. TALLERES + 7. CHARLAS
-- (Deben insertarse juntos en el mismo BEGIN/COMMIT por los triggers diferidos)
INSERT INTO public.publicaciones (
    id_publicacion, id_empresa, tipo, titulo, descripcion,
    destacada, estado, inscripcion, cupo_maximo, precio, moneda, publicada_en
) VALUES
    (
        1, 4, 'lugar', 'Estudio Barro Vivo - Sede Cala Cala',
        'Taller equipado con 8 tornos eléctricos, horno de alta temperatura y área de esmaltado.',
        true, 'publicada', 'no_aplica', NULL, 0.00, 'BOB', now()
    ),
    (
        2, 4, 'taller', 'Iniciación al Torno Alfarero',
        'Aprende a centrar la arcilla y crear tus primeras piezas utilitarias en 4 sesiones.',
        true, 'publicada', 'abierta', 12, 120.00, 'BOB', now()
    ),
    (
        3, 4, 'taller', 'Diseño y Esmaltado de Piezas (Online)',
        'Teoría del color en esmaltes cerámicos y técnicas de acabado desde casa.',
        false, 'publicada', 'abierta', 25, 0.00, 'BOB', now()
    ),
    (
        4, 5, 'charla', 'Narrativa Visual en Fotografía Urbana',
        'Charla práctica sobre luz natural, encuadre y cómo contar historias en la calle.',
        true, 'publicada', 'abierta', 40, 50.00, 'BOB', now()
    );

INSERT INTO public.lugares (
    id_publicacion, ciudad, direccion, zona, latitud, longitud, capacidad, horario
) VALUES (
    1, 'Cochabamba', 'Av. Simón López #1240', 'Cala Cala',
    -17.372500, -66.165200, 20, 'Lun-Sáb 09:00 a 19:00'
);

INSERT INTO public.talleres (
    id_publicacion, id_lugar, inicio_en, fin_en, modalidad, ubicacion, enlace_en_linea, nivel
) VALUES
    (
        2, 1, now() + interval '7 days', now() + interval '7 days 3 hours',
        'presencial', NULL, NULL, 'Principiante'
    ),
    (
        3, NULL, now() + interval '10 days', now() + interval '10 days 2 hours',
        'virtual', NULL, 'https://meet.hobbify.test/esmaltado-online', 'Intermedio'
    );

INSERT INTO public.charlas (
    id_publicacion, id_lugar, inicio_en, fin_en, modalidad, ubicacion, enlace_en_linea, ponente
) VALUES (
    4, NULL, now() + interval '14 days', now() + interval '14 days 2 hours',
    'hibrida', 'Auditorio Lente Sur, Sopocachi #450', 'https://meet.hobbify.test/charla-urbana', 'Sofía Mendoza'
);

-- 8. PUBLICACION_CATEGORIA
INSERT INTO public.publicacion_categoria (id_publicacion, id_categoria) VALUES
    (1, 3),
    (2, 3),
    (3, 1),
    (4, 4);

-- 9. USUARIO_CATEGORIA
INSERT INTO public.usuario_categoria (id_usuario, id_categoria) VALUES
    (1, 3),
    (1, 4),
    (2, 2),
    (3, 1);

-- 10. SEGUIDOS
INSERT INTO public.seguidos (id_usuario, id_empresa) VALUES
    (1, 4),
    (1, 5),
    (2, 4);

-- 11. FAVORITOS
INSERT INTO public.favoritos (id_usuario, id_publicacion) VALUES
    (1, 2),
    (2, 4),
    (3, 1);

-- 12. VISITAS_PUBLICACION (una autenticada y una anónima)
INSERT INTO public.visitas_publicacion (id_visita, id_publicacion, id_usuario, sesion_hash) VALUES
    (1, 2, 1, NULL),
    (2, 4, NULL, repeat('a', 64));

-- 13. INSCRIPCIONES
-- pub 3 es gratuita (0.00) -> el trigger la pasa automáticamente a 'confirmada'
-- pub 2 y pub 4 son de pago -> el trigger las deja en 'pendiente_pago'
INSERT INTO public.inscripciones (id_inscripcion, id_usuario, id_publicacion, importe_acordado, moneda) VALUES
    (1, 1, 3, 0.00, 'BOB'),
    (2, 2, 2, 120.00, 'BOB'),
    (3, 3, 4, 50.00, 'BOB');

-- 14. SUSCRIPCIONES (se insertan en 'pendiente' antes de registrar su pago aprobado)
INSERT INTO public.suscripciones (
    id_suscripcion, id_empresa, plan, fecha_inicio, fecha_fin, importe_acordado, moneda, estado
) VALUES
    (1, 4, 'pro_mensual', CURRENT_DATE, CURRENT_DATE + 30, 199.00, 'BOB', 'pendiente'),
    (2, 5, 'basico_mensual', CURRENT_DATE, CURRENT_DATE + 30, 99.00, 'BOB', 'pendiente');

-- 15. PAGOS
-- Al insertar un pago 'aprobado', el trigger confirma automáticamente la inscripción 2 y activa la suscripción 1.
INSERT INTO public.pagos (
    id_pago, id_inscripcion, id_suscripcion, proveedor, cuenta_pasarela_ref,
    referencia_externa, monto, moneda, comision, metodo, estado, pagado_en
) VALUES
    (1, 2, NULL, 'stripe', 'acct_hobbify_barrovivo_04', 'pi_seed_insc_002', 120.00, 'BOB', 4.50, 'tarjeta', 'aprobado', now()),
    (2, 3, NULL, 'stripe', 'acct_hobbify_lentesur_05', 'pi_seed_insc_003', 50.00, 'BOB', 2.00, 'qr', 'pendiente', NULL),
    (3, NULL, 1, 'stripe', 'acct_hobbify_barrovivo_04', 'pi_seed_susc_001', 199.00, 'BOB', 7.00, 'tarjeta', 'aprobado', now());

-- Asignamos código QR a la inscripción 2 (ahora que ya está confirmada por el pago aprobado)
UPDATE public.inscripciones
SET codigo_qr = 'QR-HOBBIFY-002'
WHERE id_inscripcion = 2;

-- 16. RESENAS (requiere inscripciones en estado 'confirmada')
INSERT INTO public.resenas (id_inscripcion, puntuacion, comentario) VALUES
    (1, 5, 'Muy buena explicación sobre tipos de esmaltes, súper recomendado.'),
    (2, 4, 'Excelente taller presencial y los tornos están en muy buen estado.');

-- 17. NOTIFICACIONES
INSERT INTO public.notificaciones (id_notificacion, id_usuario, id_publicacion, titulo, mensaje, leida) VALUES
    (1, 1, 3, 'Inscripción confirmada', 'Tu inscripción al taller de esmaltado online fue confirmada.', false),
    (2, 2, 2, 'Pago aprobado', 'Recibimos tu pago para Iniciación al Torno Alfarero. Ya tienes tu QR disponible.', true);

-- Sincronizar secuencias IDENTITY para que los próximos INSERT desde Java no colisionen
SELECT setval(pg_get_serial_sequence('public.usuarios', 'id_usuario'), (SELECT MAX(id_usuario) FROM public.usuarios));
SELECT setval(pg_get_serial_sequence('public.categorias', 'id_categoria'), (SELECT MAX(id_categoria) FROM public.categorias));
SELECT setval(pg_get_serial_sequence('public.publicaciones', 'id_publicacion'), (SELECT MAX(id_publicacion) FROM public.publicaciones));
SELECT setval(pg_get_serial_sequence('public.visitas_publicacion', 'id_visita'), (SELECT MAX(id_visita) FROM public.visitas_publicacion));
SELECT setval(pg_get_serial_sequence('public.inscripciones', 'id_inscripcion'), (SELECT MAX(id_inscripcion) FROM public.inscripciones));
SELECT setval(pg_get_serial_sequence('public.notificaciones', 'id_notificacion'), (SELECT MAX(id_notificacion) FROM public.notificaciones));
SELECT setval(pg_get_serial_sequence('public.suscripciones', 'id_suscripcion'), (SELECT MAX(id_suscripcion) FROM public.suscripciones));
SELECT setval(pg_get_serial_sequence('public.pagos', 'id_pago'), (SELECT MAX(id_pago) FROM public.pagos));

COMMIT;
