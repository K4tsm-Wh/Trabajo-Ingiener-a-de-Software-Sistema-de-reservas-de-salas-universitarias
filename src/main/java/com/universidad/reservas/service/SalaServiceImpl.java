package com.universidad.reservas.service;

import com.universidad.reservas.exception.NotFoundException;
import com.universidad.reservas.exception.ValidationException;
import com.universidad.reservas.model.Sala;
import com.universidad.reservas.repository.SalaRepository;
import java.util.List;

public class SalaServiceImpl implements SalaService {

    private final SalaRepository salaRepository;

    public SalaServiceImpl(SalaRepository salaRepository) {
        this.salaRepository = salaRepository;
    }

    @Override
    public Sala registrar(Sala sala) {
        if (sala.getNombre() == null || sala.getNombre().isBlank()) {
            throw new ValidationException("El nombre de la sala es requerido.");
        }
        if (sala.getTipo() == null || sala.getTipo().isBlank()) {
            throw new ValidationException("El tipo de sala es requerido.");
        }
        if (sala.getCapacidad() == null || sala.getCapacidad() <= 0) {
            throw new ValidationException("La capacidad de la sala debe ser un número positivo.");
        }
        if (sala.getUbicacion() == null || sala.getUbicacion().isBlank()) {
            throw new ValidationException("La ubicación de la sala es requerida.");
        }
        return salaRepository.save(sala);
    }

    @Override
    public List<Sala> listarTodas() {
        return salaRepository.findAll();
    }

    @Override
    public Sala obtenerPorId(Long id) {
        return salaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Sala no encontrada con ID: " + id));
    }
}
