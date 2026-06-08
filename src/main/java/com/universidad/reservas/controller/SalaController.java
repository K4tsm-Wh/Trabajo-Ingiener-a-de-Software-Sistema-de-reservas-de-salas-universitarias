package com.universidad.reservas.controller;

import com.universidad.reservas.exception.ValidationException;
import com.universidad.reservas.model.Sala;
import com.universidad.reservas.service.ReservaService;
import com.universidad.reservas.service.SalaService;
import io.javalin.http.Context;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

public class SalaController {

    private final SalaService salaService;
    private final ReservaService reservaService;

    public SalaController(SalaService salaService, ReservaService reservaService) {
        this.salaService = salaService;
        this.reservaService = reservaService;
    }

    public void listar(Context ctx) {
        List<Sala> salas = salaService.listarTodas();
        ctx.json(salas);
        ctx.status(200);
    }

    public void registrar(Context ctx) {
        Sala sala = ctx.bodyAsClass(Sala.class);
        Sala nuevaSala = salaService.registrar(sala);
        ctx.json(nuevaSala);
        ctx.status(201);
    }

    public void consultarDisponibilidad(Context ctx) {
        String fechaParam = ctx.queryParam("fecha");
        String horaInicioParam = ctx.queryParam("horaInicio");
        String horaFinParam = ctx.queryParam("horaFin");

        if (fechaParam == null || horaInicioParam == null || horaFinParam == null) {
            throw new ValidationException("Los parámetros query 'fecha', 'horaInicio' y 'horaFin' son requeridos.");
        }

        LocalDate fecha;
        LocalTime horaInicio;
        LocalTime horaFin;

        try {
            fecha = LocalDate.parse(fechaParam);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Formato de fecha inválido. Utilice YYYY-MM-DD.");
        }

        try {
            horaInicio = LocalTime.parse(horaInicioParam);
            horaFin = LocalTime.parse(horaFinParam);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Formato de hora inválido. Utilice HH:mm (ej. 14:30).");
        }

        List<Sala> disponibles = reservaService.consultarSalasDisponibles(fecha, horaInicio, horaFin);
        ctx.json(disponibles);
        ctx.status(200);
    }
}
