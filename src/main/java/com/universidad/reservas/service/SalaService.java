package com.universidad.reservas.service;

import com.universidad.reservas.model.Sala;
import java.util.List;

public interface SalaService {
    Sala registrar(Sala sala);
    List<Sala> listarTodas();
    Sala obtenerPorId(Long id);
}
