package com.universidad.reservas.service;

import com.universidad.reservas.model.EstadoReserva;
import com.universidad.reservas.model.Reserva;
import com.universidad.reservas.model.Sala;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface ReservaService {
    Reserva crearReserva(Long usuarioId, Long salaId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin);
    Reserva cancelarReserva(Long reservaId, Long usuarioId);
    Reserva cambiarEstadoReserva(Long reservaId, EstadoReserva nuevoEstado, Long adminId);
    List<Reserva> listarHistorialCompleto();
    List<Reserva> filtrarReservas(Long salaId, LocalDate fecha, EstadoReserva estado);
    List<Sala> consultarSalasDisponibles(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin);
}
