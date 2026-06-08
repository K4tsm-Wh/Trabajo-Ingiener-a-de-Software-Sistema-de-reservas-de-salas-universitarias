package com.universidad.reservas.controller;

import com.universidad.reservas.model.Usuario;
import com.universidad.reservas.service.UsuarioService;
import io.javalin.http.Context;
import java.util.Map;

public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    public void login(Context ctx) {
        Map<String, String> body = ctx.bodyAsClass(Map.class);
        String email = body.get("email");
        String password = body.get("password");

        Usuario usuario = usuarioService.login(email, password);
        ctx.json(usuario);
        ctx.status(200);
    }
}
