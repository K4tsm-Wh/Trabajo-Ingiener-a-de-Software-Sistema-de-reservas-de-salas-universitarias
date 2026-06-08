package com.universidad.reservas.repository;

import com.universidad.reservas.model.Sala;
import java.util.List;
import java.util.Optional;

public interface SalaRepository {
    Sala save(Sala sala);
    Optional<Sala> findById(Long id);
    List<Sala> findAll();
}
