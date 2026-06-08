package com.universidad.reservas.controller;

import com.universidad.reservas.model.Usuario;
import com.universidad.reservas.service.UsuarioService;
import io.javalin.http.Context;

public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    public void registrar(Context ctx) {
        Usuario usuario = ctx.bodyAsClass(Usuario.class);
        Usuario nuevoUsuario = usuarioService.registrar(usuario);
        ctx.json(nuevoUsuario);
        ctx.status(201);
    }
}
