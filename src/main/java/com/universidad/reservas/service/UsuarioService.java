package com.universidad.reservas.service;

import com.universidad.reservas.model.Usuario;

public interface UsuarioService {
    Usuario registrar(Usuario usuario);
    Usuario login(String email, String password);
}
