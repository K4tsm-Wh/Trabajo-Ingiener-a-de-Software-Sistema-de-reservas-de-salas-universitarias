package com.universidad.reservas.service;

import com.universidad.reservas.exception.ConflictException;
import com.universidad.reservas.exception.UnauthorizedException;
import com.universidad.reservas.exception.ValidationException;
import com.universidad.reservas.model.Usuario;
import com.universidad.reservas.repository.UsuarioRepository;

public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioServiceImpl(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public Usuario registrar(Usuario usuario) {
        if (usuario.getNombre() == null || usuario.getNombre().isBlank()) {
            throw new ValidationException("El nombre es requerido.");
        }
        if (usuario.getEmail() == null || usuario.getEmail().isBlank()) {
            throw new ValidationException("El email es requerido.");
        }
        if (usuario.getPassword() == null || usuario.getPassword().isBlank()) {
            throw new ValidationException("La contraseña es requerida.");
        }
        if (usuario.getRol() == null) {
            throw new ValidationException("El rol es requerido.");
        }

        if (usuarioRepository.findByEmail(usuario.getEmail()).isPresent()) {
            throw new ConflictException("El email ya está registrado.");
        }

        return usuarioRepository.save(usuario);
    }

    @Override
    public Usuario login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new ValidationException("Email y contraseña son requeridos.");
        }

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Credenciales inválidas."));

        if (!usuario.getPassword().equals(password)) {
            throw new UnauthorizedException("Credenciales inválidas.");
        }

        return usuario;
    }
}
