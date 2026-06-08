package com.universidad.reservas.controller;

import com.universidad.reservas.exception.ValidationException;
import com.universidad.reservas.model.EstadoReserva;
import com.universidad.reservas.model.Reserva;
import com.universidad.reservas.service.ReservaService;
import io.javalin.http.Context;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    private Long obtenerUsuarioAutenticado(Context ctx) {
        String userIdStr = ctx.header("X-User-Id");
        if (userIdStr == null || userIdStr.isBlank()) {
            throw new ValidationException("Acceso denegado: Cabecera 'X-User-Id' es requerida para autenticación.");
        }
        try {
            return Long.parseLong(userIdStr);
        } catch (NumberFormatException e) {
            throw new ValidationException("Cabecera 'X-User-Id' inválida.");
        }
    }

    public void crear(Context ctx) {
        Long usuarioId = obtenerUsuarioAutenticado(ctx);
        Map<String, Object> body = ctx.bodyAsClass(Map.class);

        if (!body.containsKey("salaId") || !body.containsKey("fecha") || 
            !body.containsKey("horaInicio") || !body.containsKey("horaFin")) {
            throw new ValidationException("Los campos 'salaId', 'fecha', 'horaInicio' y 'horaFin' son requeridos.");
        }

        Long salaId = Long.valueOf(body.get("salaId").toString());
        LocalDate fecha;
        LocalTime horaInicio;
        LocalTime horaFin;

        try {
            fecha = LocalDate.parse(body.get("fecha").toString());
        } catch (DateTimeParseException e) {
            throw new ValidationException("Formato de fecha inválido. Utilice YYYY-MM-DD.");
        }

        try {
            horaInicio = LocalTime.parse(body.get("horaInicio").toString());
            horaFin = LocalTime.parse(body.get("horaFin").toString());
        } catch (DateTimeParseException e) {
            throw new ValidationException("Formato de hora inválido. Utilice HH:mm.");
        }

        Reserva reserva = reservaService.crearReserva(usuarioId, salaId, fecha, horaInicio, horaFin);
        ctx.json(reserva);
        ctx.status(201);
    }

    public void cancelar(Context ctx) {
        Long usuarioId = obtenerUsuarioAutenticado(ctx);
        Long reservaId;
        try {
            reservaId = Long.parseLong(ctx.pathParam("id"));
        } catch (NumberFormatException e) {
            throw new ValidationException("ID de reserva inválido.");
        }

        Reserva reserva = reservaService.cancelarReserva(reservaId, usuarioId);
        ctx.json(reserva);
        ctx.status(200);
    }

    public void cambiarEstadoAdmin(Context ctx) {
        Long adminId = obtenerUsuarioAutenticado(ctx);
        Long reservaId;
        try {
            reservaId = Long.parseLong(ctx.pathParam("id"));
        } catch (NumberFormatException e) {
            throw new ValidationException("ID de reserva inválido.");
        }

        String estadoStr = null;
        try {
            Map<String, String> body = ctx.bodyAsClass(Map.class);
            if (body != null) {
                estadoStr = body.get("estado");
            }
        } catch (Exception ignored) {
        }

        if (estadoStr == null) {
            estadoStr = ctx.queryParam("estado");
        }

        if (estadoStr == null || estadoStr.isBlank()) {
            throw new ValidationException("El campo 'estado' (APROBADA/RECHAZADA) es requerido.");
        }

        EstadoReserva nuevoEstado;
        try {
            nuevoEstado = EstadoReserva.valueOf(estadoStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Estado inválido. Debe ser APROBADA o RECHAZADA.");
        }

        Reserva reserva = reservaService.cambiarEstadoReserva(reservaId, nuevoEstado, adminId);
        ctx.json(reserva);
        ctx.status(200);
    }

    public void listarOFiltrar(Context ctx) {
        String salaIdParam = ctx.queryParam("salaId");
        String fechaParam = ctx.queryParam("fecha");
        String estadoParam = ctx.queryParam("estado");

        Long salaId = null;
        LocalDate fecha = null;
        EstadoReserva estado = null;

        if (salaIdParam != null && !salaIdParam.isBlank()) {
            try {
                salaId = Long.parseLong(salaIdParam);
            } catch (NumberFormatException e) {
                throw new ValidationException("Parámetro 'salaId' inválido.");
            }
        }

        if (fechaParam != null && !fechaParam.isBlank()) {
            try {
                fecha = LocalDate.parse(fechaParam);
            } catch (DateTimeParseException e) {
                throw new ValidationException("Parámetro 'fecha' inválido. Debe ser YYYY-MM-DD.");
            }
        }

        if (estadoParam != null && !estadoParam.isBlank()) {
            try {
                estado = EstadoReserva.valueOf(estadoParam.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ValidationException("Parámetro 'estado' inválido. Valores válidos: PENDIENTE, APROBADA, RECHAZADA, CANCELADA.");
            }
        }

        List<Reserva> reservas;
        if (salaId != null || fecha != null || estado != null) {
            reservas = reservaService.filtrarReservas(salaId, fecha, estado);
        } else {
            reservas = reservaService.listarHistorialCompleto();
        }

        ctx.json(reservas);
        ctx.status(200);
    }
}
