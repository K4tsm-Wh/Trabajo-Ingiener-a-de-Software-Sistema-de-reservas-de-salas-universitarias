package com.universidad.reservas.service;

import com.universidad.reservas.exception.ConflictException;
import com.universidad.reservas.exception.NotFoundException;
import com.universidad.reservas.exception.UnauthorizedException;
import com.universidad.reservas.exception.ValidationException;
import com.universidad.reservas.model.EstadoReserva;
import com.universidad.reservas.model.Reserva;
import com.universidad.reservas.model.Rol;
import com.universidad.reservas.model.Sala;
import com.universidad.reservas.model.Usuario;
import com.universidad.reservas.repository.ReservaRepository;
import com.universidad.reservas.repository.SalaRepository;
import com.universidad.reservas.repository.UsuarioRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class ReservaServiceImpl implements ReservaService {

    private final ReservaRepository reservaRepository;
    private final UsuarioRepository usuarioRepository;
    private final SalaRepository salaRepository;

    // Mapa concurrente para sincronizar las peticiones de reserva por ID de sala
    private final ConcurrentHashMap<Long, Object> locksDeSala = new ConcurrentHashMap<>();

    public ReservaServiceImpl(ReservaRepository reservaRepository,
                              UsuarioRepository usuarioRepository,
                              SalaRepository salaRepository) {
        this.reservaRepository = reservaRepository;
        this.usuarioRepository = usuarioRepository;
        this.salaRepository = salaRepository;
    }

    private Object obtenerLockPorSala(Long salaId) {
        return locksDeSala.computeIfAbsent(salaId, k -> new Object());
    }

    @Override
    public Reserva crearReserva(Long usuarioId, Long salaId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin) {
        if (usuarioId == null) throw new ValidationException("El ID de usuario es requerido.");
        if (salaId == null) throw new ValidationException("El ID de sala es requerido.");
        if (fecha == null) throw new ValidationException("La fecha de reserva es requerida.");
        if (horaInicio == null) throw new ValidationException("La hora de inicio es requerida.");
        if (horaFin == null) throw new ValidationException("La hora de fin es requerida.");

        // Validar que la hora de inicio sea anterior a la de fin
        if (horaInicio.isAfter(horaFin) || horaInicio.equals(horaFin)) {
            throw new ValidationException("La hora de inicio debe ser anterior a la hora de fin.");
        }

        // Validar que la fecha sea futura o actual
        LocalDate hoy = LocalDate.now();
        if (fecha.isBefore(hoy)) {
            throw new ValidationException("No se permiten crear reservas con fechas pasadas.");
        }
        if (fecha.equals(hoy) && horaInicio.isBefore(LocalTime.now())) {
            throw new ValidationException("No se permiten crear reservas con horas de inicio en el pasado.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado con ID: " + usuarioId));

        Sala sala = salaRepository.findById(salaId)
                .orElseThrow(() -> new NotFoundException("Sala no encontrada con ID: " + salaId));

        // Mecanismo preventivo automatizado mediante sincronización a nivel de sala
        synchronized (obtenerLockPorSala(salaId)) {
            List<Reserva> solapadas = reservaRepository.findOverlappingReservations(salaId, fecha, horaInicio, horaFin);
            if (!solapadas.isEmpty()) {
                throw new ConflictException("La sala '" + sala.getNombre() + "' ya cuenta con una reserva activa en el horario seleccionado.");
            }

            Reserva nuevaReserva = new Reserva(fecha, horaInicio, horaFin, EstadoReserva.PENDIENTE, usuario, sala);
            return reservaRepository.save(nuevaReserva);
        }
    }

    @Override
    public Reserva cancelarReserva(Long reservaId, Long usuarioId) {
        if (reservaId == null) throw new ValidationException("El ID de reserva es requerido.");
        if (usuarioId == null) throw new ValidationException("El ID del usuario es requerido.");

        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new NotFoundException("Reserva no encontrada con ID: " + reservaId));

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado con ID: " + usuarioId));

        // Validar que el usuario sea el dueño de la reserva o un administrador
        if (!reserva.getUsuario().getId().equals(usuarioId) && usuario.getRol() != Rol.ADMINISTRADOR) {
            throw new UnauthorizedException("No tiene autorización para cancelar esta reserva.");
        }

        reserva.setEstado(EstadoReserva.CANCELADA);
        return reservaRepository.save(reserva);
    }

    @Override
    public Reserva cambiarEstadoReserva(Long reservaId, EstadoReserva nuevoEstado, Long adminId) {
        if (reservaId == null) throw new ValidationException("El ID de reserva es requerido.");
        if (nuevoEstado == null) throw new ValidationException("El nuevo estado es requerido.");
        if (adminId == null) throw new ValidationException("El ID de administrador es requerido.");

        Usuario admin = usuarioRepository.findById(adminId)
                .orElseThrow(() -> new NotFoundException("Administrador no encontrado con ID: " + adminId));

        if (admin.getRol() != Rol.ADMINISTRADOR) {
            throw new UnauthorizedException("Solo los usuarios con rol de 'Administrador' pueden aprobar o rechazar reservas.");
        }

        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new NotFoundException("Reserva no encontrada con ID: " + reservaId));

        // Una reserva que ya ha sido 'Cancelada' NO puede ser aprobada bajo ninguna circunstancia
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new ValidationException("Una reserva que ya ha sido 'Cancelada' no puede ser aprobada ni rechazada.");
        }

        reserva.setEstado(nuevoEstado);
        return reservaRepository.save(reserva);
    }

    @Override
    public List<Reserva> listarHistorialCompleto() {
        return reservaRepository.findAll();
    }

    @Override
    public List<Reserva> filtrarReservas(Long salaId, LocalDate fecha, EstadoReserva estado) {
        return reservaRepository.findByFilters(salaId, fecha, estado);
    }

    @Override
    public List<Sala> consultarSalasDisponibles(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin) {
        if (fecha == null) throw new ValidationException("La fecha es requerida.");
        if (horaInicio == null) throw new ValidationException("La hora de inicio es requerida.");
        if (horaFin == null) throw new ValidationException("La hora de fin es requerida.");

        if (horaInicio.isAfter(horaFin) || horaInicio.equals(horaFin)) {
            throw new ValidationException("La hora de inicio debe ser anterior a la hora de fin.");
        }

        List<Sala> todasLasSalas = salaRepository.findAll();
        List<Sala> salasDisponibles = new ArrayList<>();

        for (Sala sala : todasLasSalas) {
            List<Reserva> solapadas = reservaRepository.findOverlappingReservations(sala.getId(), fecha, horaInicio, horaFin);
            if (solapadas.isEmpty()) {
                salasDisponibles.add(sala);
            }
        }
        return salasDisponibles;
    }
}
