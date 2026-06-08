package com.universidad.reservas.repository;

import com.universidad.reservas.model.EstadoReserva;
import com.universidad.reservas.model.Reserva;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface ReservaRepository {
    Reserva save(Reserva reserva);
    Optional<Reserva> findById(Long id);
    List<Reserva> findAll();
    List<Reserva> findByFilters(Long salaId, LocalDate fecha, EstadoReserva estado);
    List<Reserva> findOverlappingReservations(Long salaId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin);
}
