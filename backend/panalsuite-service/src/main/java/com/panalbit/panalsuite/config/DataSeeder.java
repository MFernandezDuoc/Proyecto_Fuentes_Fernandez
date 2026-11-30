package com.panalbit.panalsuite.config;

import com.panalbit.panalsuite.model.AppUser;
import com.panalbit.panalsuite.model.ChangeEntryEntity;
import com.panalbit.panalsuite.model.CommentEntity;
import com.panalbit.panalsuite.model.EvidenceEntity;
import com.panalbit.panalsuite.model.TicketEntity;
import com.panalbit.panalsuite.repository.AppUserRepository;
import com.panalbit.panalsuite.repository.TicketRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Carga datos de ejemplo la primera vez que se levanta el servicio. */
@Component
public class DataSeeder implements CommandLineRunner {

    private final AppUserRepository userRepository;
    private final TicketRepository ticketRepository;

    public DataSeeder(AppUserRepository userRepository, TicketRepository ticketRepository) {
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() == 0) {
            String password = "1234";
            userRepository.saveAll(List.of(
                    new AppUser("U-01", "solicitante", "Carolina Soto", "carolina.soto@panalbit.cl", "SOLICITANTE", true, password),
                    new AppUser("U-02", "resolutor", "Diego Munoz", "diego.munoz@panalbit.cl", "RESOLUTOR", true, password),
                    new AppUser("U-03", "supervisor", "Paula Rivas", "paula.rivas@panalbit.cl", "SUPERVISOR", true, password),
                    new AppUser("U-04", "gerencia", "Andres Leon", "andres.leon@panalbit.cl", "GERENCIA", true, password),
                    new AppUser("U-05", "admin", "Martin Fuentes", "martin.fuentes@panalbit.cl", "ADMINISTRADOR", true, password)
            ));
        }

        if (ticketRepository.count() == 0) {
            List<TicketEntity> initial = List.of(
                    ticket("C-1001", "Falla de conexion en caja 3", "Infraestructura", "Redes", "CRITICAL", "OPEN",
                            "Sucursal Alameda", "Carolina Soto", "Infraestructura", "Diego Munoz",
                            "La caja 3 pierde la conexion con el servidor cada 10 minutos.", 3, 3, "-", "Abierto", "Carolina Soto"),
                    ticket("C-1002", "Error al imprimir boleta", "Software", "Punto de venta", "HIGH", "IN_PROGRESS",
                            "Sucursal Providencia", "Carolina Soto", "Soporte Aplicaciones", "Diego Munoz",
                            "Al cerrar la venta la impresora responde con error de formato.", 8, 2, "Abierto", "En progreso", "Diego Munoz"),
                    ticket("C-1003", "Solicitud de usuario nuevo en Retail", "Acceso", "Usuarios y permisos", "MEDIUM", "PENDING",
                            "Casa matriz", "Marcela Diaz", "Mesa de Ayuda", null,
                            "Se requiere crear acceso de solo lectura para el nuevo analista.", 26, 20, "Abierto", "Pendiente", "Paula Rivas"),
                    ticket("C-1004", "Lentitud en modulo de cobranzas", "Software", "Rendimiento", "HIGH", "IN_PROGRESS",
                            "Sucursal Nunoa", "Andres Leon", "Soporte Aplicaciones", "Diego Munoz",
                            "El listado de cobranzas demora mas de 30 segundos en cargar.", 30, 6, "Abierto", "En progreso", "Diego Munoz"),
                    ticket("C-1005", "Cambio de direccion de facturacion", "Administrativo", "Facturacion", "LOW", "RESOLVED",
                            "Casa matriz", "Marcela Diaz", "Administracion", "Paula Rivas",
                            "Actualizar la direccion de facturacion del cliente Legal Andes.", 50, 28, "En progreso", "Resuelto", "Paula Rivas"),
                    ticket("C-1006", "Tablet de terreno sin sincronizar", "Infraestructura", "Movilidad", "HIGH", "PENDING",
                            "Terreno - Zona Sur", "Diego Munoz", "Infraestructura", null,
                            "Una tablet de terreno lleva tres dias sin sincronizar.", 54, 48, "Abierto", "Pendiente", "Paula Rivas"),
                    ticket("C-1007", "Farmacia requiere modulo de recetas", "Requerimiento", "Producto", "MEDIUM", "OPEN",
                            "Cliente Farmacias Cruz", "Paula Rivas", "Producto", null,
                            "El cliente pide evaluar un modulo de recetas con trazabilidad.", 72, 72, "-", "Abierto", "Paula Rivas"),
                    ticket("C-1008", "Filtro de tickets por sucursal", "Requerimiento", "Producto", "LOW", "IN_PROGRESS",
                            "Casa matriz", "Andres Leon", "Producto", "Paula Rivas",
                            "Permitir filtrar la bandeja por sucursal.", 96, 40, "Abierto", "En progreso", "Paula Rivas"),
                    ticket("C-1009", "Caida de servicio de correo", "Infraestructura", "Servidores", "CRITICAL", "RESOLVED",
                            "Casa matriz", "Carolina Soto", "Infraestructura", "Diego Munoz",
                            "El servidor de correo dejo de responder y afecto las notificaciones.", 120, 110, "En progreso", "Resuelto", "Diego Munoz"),
                    ticket("C-1010", "Curso de uso de la app para proveedores", "Capacitacion", "Usuarios", "LOW", "CLOSED",
                            "Sucursal Alameda", "Marcela Diaz", "Mesa de Ayuda", "Paula Rivas",
                            "Capacitacion de una hora para proveedores.", 200, 150, "Resuelto", "Cerrado", "Paula Rivas")
            );

            Map<String, TicketEntity> byId = initial.stream()
                    .collect(Collectors.toMap(TicketEntity::getId, Function.identity()));

            byId.get("C-1002").addComment(new CommentEntity("K-1", "Diego Munoz",
                    "Se solicito al proveedor la configuracion de la impresora.", hoursAgo(4)));
            byId.get("C-1002").addEvidence(new EvidenceEntity("E-1",
                    "Pantalla con el error de impresion", null, hoursAgo(3)));
            byId.get("C-1004").addComment(new CommentEntity("K-2", "Diego Munoz",
                    "Se agrego un indice a la consulta del listado.", hoursAgo(6)));
            byId.get("C-1009").addEvidence(new EvidenceEntity("E-2",
                    "Grafico de disponibilidad del servicio", "Santiago, Chile", hoursAgo(112)));

            ticketRepository.saveAll(initial);
        }
    }

    private TicketEntity ticket(String id, String title, String type, String category, String priority,
                                String status, String branch, String requester, String team, String assigned,
                                String description, int createdHoursAgo, int updatedHoursAgo,
                                String oldStatus, String newStatus, String changedBy) {
        TicketEntity ticket = new TicketEntity();
        ticket.setId(id);
        ticket.setTitle(title);
        ticket.setType(type);
        ticket.setCategory(category);
        ticket.setPriority(priority);
        ticket.setStatus(status);
        ticket.setBranch(branch);
        ticket.setRequesterName(requester);
        ticket.setResolverTeam(team);
        ticket.setAssignedTo(assigned);
        ticket.setDescription(description);
        ticket.setCreatedAt(hoursAgo(createdHoursAgo));
        ticket.setUpdatedAt(hoursAgo(updatedHoursAgo));
        ticket.addHistory(new ChangeEntryEntity("H-" + id.substring(2), "Estado",
                oldStatus, newStatus, changedBy, hoursAgo(updatedHoursAgo)));
        return ticket;
    }

    private long hoursAgo(int hours) {
        return System.currentTimeMillis() - hours * 60L * 60L * 1000L;
    }
}
