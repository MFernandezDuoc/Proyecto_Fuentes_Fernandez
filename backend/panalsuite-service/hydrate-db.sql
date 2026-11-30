-- =============================================================================
-- Hidratar la base de datos PanalSuite con datos aleatorios.
--
-- Se puede ejecutar desde phpMyAdmin (pestaña SQL) o con hydrate-db.cmd.
-- Antes de insertar borra solo los registros creados por este script (prefijo
-- HYD-), por lo que se puede correr las veces que quiera sin duplicar datos.
--
-- Cantidad por defecto: 20 usuarios y 100 tickets. Se puede cambiar con:
--   SET @hyd_users = 12;  SET @hyd_tickets = 60;  CALL HydratePanalSuite(...);
-- o pasando los numeros al hydrate-db.cmd.
-- =============================================================================

DROP PROCEDURE IF EXISTS HydratePanalSuite;

DELIMITER $$

CREATE PROCEDURE HydratePanalSuite(IN p_users INT, IN p_tickets INT)
BEGIN
    DECLARE i INT DEFAULT 1;
    DECLARE j INT DEFAULT 1;
    DECLARE v_ticket_id VARCHAR(255);
    DECLARE v_username VARCHAR(255);
    DECLARE v_person VARCHAR(255);
    DECLARE v_created BIGINT;
    DECLARE v_updated BIGINT;
    DECLARE v_children INT;

    -- Limpieza de la hidratacion anterior (respeta los datos originales).
    DELETE FROM ticket_history    WHERE ticket_id LIKE 'HYD-C-%';
    DELETE FROM ticket_evidences  WHERE ticket_id LIKE 'HYD-C-%';
    DELETE FROM ticket_comments   WHERE ticket_id LIKE 'HYD-C-%';
    DELETE FROM tickets           WHERE id LIKE 'HYD-C-%';
    DELETE FROM app_users         WHERE id LIKE 'HYD-U-%';

    -- Usuarios aleatorios.
    WHILE i <= p_users DO
        SET v_username = CONCAT('hidratado_', i);
        SET v_person = ELT(FLOOR(1 + RAND() * 12),
            'Camila Rojas', 'Felipe Sanchez', 'Javiera Munoz', 'Nicolas Herrera',
            'Valentina Silva', 'Cristobal Fuentes', 'Antonia Vargas', 'Rodrigo Perez',
            'Francisca Loyola', 'Ignacio Burgos', 'Renata Catalan', 'Sebastian Ortiz');

        INSERT INTO app_users (id, active, email, full_name, password, role, username)
        VALUES (
            CONCAT('HYD-U-', i),
            IF(RAND() < 0.85, 1, 0),
            CONCAT(v_username, '@panalbit.cl'),
            v_person,
            '1234',
            ELT(FLOOR(1 + RAND() * 5), 'SOLICITANTE', 'RESOLUTOR', 'SUPERVISOR', 'GERENCIA', 'ADMINISTRADOR'),
            v_username
        );

        SET i = i + 1;
    END WHILE;

    -- Tickets aleatorios con comentarios, evidencias e historial.
    SET i = 1;
    WHILE i <= p_tickets DO
        SET v_ticket_id = CONCAT('HYD-C-', LPAD(i, 5, '0'));
        SET v_created = UNIX_TIMESTAMP(DATE_SUB(NOW(), INTERVAL (24 + FLOOR(RAND() * 700)) HOUR)) * 1000;
        SET v_updated = UNIX_TIMESTAMP(DATE_SUB(NOW(), INTERVAL FLOOR(RAND() * 20) HOUR)) * 1000;
        SET v_person = ELT(FLOOR(1 + RAND() * 12),
            'Camila Rojas', 'Felipe Sanchez', 'Javiera Munoz', 'Nicolas Herrera',
            'Valentina Silva', 'Cristobal Fuentes', 'Antonia Vargas', 'Rodrigo Perez',
            'Francisca Loyola', 'Ignacio Burgos', 'Renata Catalan', 'Sebastian Ortiz');

        INSERT INTO tickets (
            id, assigned_to, branch, category, created_at, description, priority,
            requester_name, resolver_team, status, title, type, updated_at
        )
        VALUES (
            v_ticket_id,
            CASE WHEN RAND() < 0.35 THEN NULL ELSE v_person END,
            ELT(FLOOR(1 + RAND() * 6), 'Sucursal Alameda', 'Sucursal Providencia', 'Casa matriz',
                'Sucursal Nunoa', 'Terreno - Zona Sur', 'Cliente Farmacias Cruz'),
            ELT(FLOOR(1 + RAND() * 6), 'Redes', 'Punto de venta', 'Usuarios y permisos',
                'Rendimiento', 'Facturacion', 'Producto'),
            v_created,
            ELT(FLOOR(1 + RAND() * 6),
                'Se detecto una incidencia durante la operacion diaria y requiere revision.',
                'El equipo reporto un comportamiento distinto al esperado en el modulo.',
                'Se solicita evaluar y dar seguimiento segun el nivel de criticidad.',
                'La situacion se presento de forma intermitente en varias sucursales.',
                'Es necesario coordinar con el area responsable para su resolucion.',
                'El cliente solicita actualizacion y confirmacion del estado.'),
            ELT(FLOOR(1 + RAND() * 4), 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL'),
            v_person,
            ELT(FLOOR(1 + RAND() * 5), 'Mesa de Ayuda', 'Infraestructura', 'Soporte Aplicaciones',
                'Administracion', 'Producto'),
            ELT(FLOOR(1 + RAND() * 6), 'OPEN', 'IN_PROGRESS', 'PENDING', 'RESOLVED', 'CLOSED', 'CANCELLED'),
            ELT(FLOOR(1 + RAND() * 10),
                'Falla intermitente en terminal de venta',
                'Solicitud de acceso para nuevo integrante',
                'Demora en la carga del modulo de reportes',
                'Error de impresion en cierre de jornada',
                'Actualizacion de datos de facturacion',
                'Sincronizacion pendiente de dispositivos',
                'Mejora en el flujo de atencion al cliente',
                'Notificaciones no llegan a los supervisores',
                'Revisar permisos del perfil de gerencia',
                'Consulta sobre el estado de un requerimiento'),
            ELT(FLOOR(1 + RAND() * 5), 'Infraestructura', 'Software', 'Acceso', 'Administrativo', 'Requerimiento'),
            v_updated
        );

        -- Comentarios (0 a 3 por ticket).
        SET v_children = FLOOR(RAND() * 4);
        SET j = 1;
        WHILE j <= v_children DO
            INSERT INTO ticket_comments (id, author_name, content, created_at, ticket_id)
            VALUES (
                CONCAT('HYD-K-', i, '-', j),
                ELT(FLOOR(1 + RAND() * 6), 'Diego Munoz', 'Paula Rivas', 'Carolina Soto',
                    'Andres Leon', 'Marcela Diaz', v_person),
                ELT(FLOOR(1 + RAND() * 6),
                    'Se reviso el caso y queda pendiente la respuesta del area responsable.',
                    'Se solicita una captura para poder reproducir el problema.',
                    'Ya se aplico el ajuste, queda validar con el usuario.',
                    'El cliente confirma que la situacion continuo durante la manana.',
                    'Se registro la incidencia en el historial de seguimiento.',
                    'Coordinada una reunion para definir los siguientes pasos.'),
                v_created + (j * 3600000),
                v_ticket_id
            );
            SET j = j + 1;
        END WHILE;

        -- Evidencias (0 a 2 por ticket).
        SET v_children = FLOOR(RAND() * 3);
        SET j = 1;
        WHILE j <= v_children DO
            INSERT INTO ticket_evidences (id, created_at, description, location, ticket_id)
            VALUES (
                CONCAT('HYD-E-', i, '-', j),
                v_created + (j * 7200000),
                ELT(FLOOR(1 + RAND() * 4), 'Captura del error reportado', 'Registro de la conversacion',
                    'Archivo adjunto por el solicitante', 'Evidencia de la verificacion interna'),
                CASE WHEN RAND() < 0.4 THEN NULL ELSE
                    ELT(FLOOR(1 + RAND() * 4), 'Santiago, Chile', 'Sucursal Alameda', 'Casa matriz', 'Terreno - Zona Sur')
                END,
                v_ticket_id
            );
            SET j = j + 1;
        END WHILE;

        -- Historial de cambios (1 o 2 por ticket).
        SET v_children = 1 + FLOOR(RAND() * 2);
        SET j = 1;
        WHILE j <= v_children DO
            INSERT INTO ticket_history (id, changed_at, changed_by, `field`, new_value, old_value, ticket_id)
            VALUES (
                CONCAT('HYD-H-', i, '-', j),
                v_created + (j * 1800000),
                v_person,
                'Estado',
                ELT(FLOOR(1 + RAND() * 6), 'Abierto', 'En progreso', 'Pendiente', 'Resuelto', 'Cerrado', 'Cancelado'),
                IF(j = 1, '-', 'Abierto'),
                v_ticket_id
            );
            SET j = j + 1;
        END WHILE;

        SET i = i + 1;
    END WHILE;
END$$

DELIMITER ;

CALL HydratePanalSuite(IFNULL(@hyd_users, 20), IFNULL(@hyd_tickets, 100));

SELECT 'Hidratacion completada' AS resultado,
       (SELECT COUNT(*) FROM app_users) AS usuarios,
       (SELECT COUNT(*) FROM tickets) AS tickets,
       (SELECT COUNT(*) FROM ticket_comments) AS comentarios,
       (SELECT COUNT(*) FROM ticket_evidences) AS evidencias,
       (SELECT COUNT(*) FROM ticket_history) AS historial;
