package com.universidad.reservas;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.universidad.reservas.controller.AuthController;
import com.universidad.reservas.controller.ReservaController;
import com.universidad.reservas.controller.SalaController;
import com.universidad.reservas.controller.UsuarioController;
import com.universidad.reservas.exception.ConflictException;
import com.universidad.reservas.exception.NotFoundException;
import com.universidad.reservas.exception.UnauthorizedException;
import com.universidad.reservas.exception.ValidationException;
import com.universidad.reservas.model.Rol;
import com.universidad.reservas.model.Sala;
import com.universidad.reservas.model.Usuario;
import com.universidad.reservas.repository.*;
import com.universidad.reservas.service.*;
import com.universidad.reservas.util.HibernateUtil;
import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;
import java.util.Map;

public class App {

    private static Javalin app;

    public static void main(String[] args) {
        // Inicializar repositorios
        UsuarioRepository usuarioRepository = new UsuarioRepositoryImpl();
        SalaRepository salaRepository = new SalaRepositoryImpl();
        ReservaRepository reservaRepository = new ReservaRepositoryImpl();

        // Inicializar servicios
        UsuarioService usuarioService = new UsuarioServiceImpl(usuarioRepository);
        SalaService salaService = new SalaServiceImpl(salaRepository);
        ReservaService reservaService = new ReservaServiceImpl(reservaRepository, usuarioRepository, salaRepository);

        // Inicializar controladores
        UsuarioController usuarioController = new UsuarioController(usuarioService);
        AuthController authController = new AuthController(usuarioService);
        SalaController salaController = new SalaController(salaService, reservaService);
        ReservaController reservaController = new ReservaController(reservaService);

        // Ejecutar semillero inicial si la DB está vacía
        ejecutarSemillero(usuarioService, salaService);

        // Crear instancia de Javalin
        app = Javalin.create(config -> {
            // Configurar ObjectMapper de Jackson para soportar LocalDate y LocalTime
            ObjectMapper objectMapper = new ObjectMapper()
                    .registerModule(new JavaTimeModule())
                    .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
            config.jsonMapper(new JavalinJackson(objectMapper, false));
        });

        // Configurar endpoints
        configurarRutas(usuarioController, authController, salaController, reservaController);

        // Manejo Global de Excepciones
        configurarManejoExcepciones();

        // Arrancar el servidor
        int puerto = 8080;
        app.start(puerto);
        System.out.println("Servidor Javalin iniciado en http://localhost:" + puerto);
    }

    public static void stop() {
        if (app != null) {
            app.stop();
        }
        HibernateUtil.shutdown();
    }

    private static void configurarRutas(UsuarioController usuarioController,
                                         AuthController authController,
                                         SalaController salaController,
                                         ReservaController reservaController) {
        // Registrar usuarios
        app.post("/usuarios", usuarioController::registrar);

        // Autenticación
        app.post("/auth/login", authController::login);

        // Salas
        app.get("/salas", salaController::listar);
        app.post("/salas", salaController::registrar);
        app.get("/salas/disponibilidad", salaController::consultarDisponibilidad);

        // Reservas
        app.post("/reservas", reservaController::crear);
        app.get("/reservas", reservaController::listarOFiltrar);
        app.post("/reservas/{id}/cancelar", reservaController::cancelar);
        app.patch("/admin/reservas/{id}", reservaController::cambiarEstadoAdmin);
    }

    private static void configurarManejoExcepciones() {
        app.exception(ValidationException.class, (e, ctx) -> {
            ctx.status(400).json(Map.of("message", e.getMessage()));
        });

        app.exception(UnauthorizedException.class, (e, ctx) -> {
            ctx.status(403).json(Map.of("message", e.getMessage()));
        });

        app.exception(NotFoundException.class, (e, ctx) -> {
            ctx.status(404).json(Map.of("message", e.getMessage()));
        });

        app.exception(ConflictException.class, (e, ctx) -> {
            ctx.status(409).json(Map.of("message", e.getMessage()));
        });

        app.exception(Exception.class, (e, ctx) -> {
            e.printStackTrace();
            ctx.status(500).json(Map.of("message", "Error interno del servidor: " + e.getMessage()));
        });
    }

    private static void ejecutarSemillero(UsuarioService usuarioService, SalaService salaService) {
        try {
            // Verificar si hay salas o usuarios y sembrar si está vacío
            if (salaService.listarTodas().isEmpty()) {
                System.out.println("Sembrando datos de prueba iniciales...");

                // Usuarios
                usuarioService.registrar(new Usuario("Admin Principal", "admin@universidad.edu", "admin123", Rol.ADMINISTRADOR));
                usuarioService.registrar(new Usuario("Juan Estudiante", "estudiante@universidad.edu", "estudiante123", Rol.ESTUDIANTE));
                usuarioService.registrar(new Usuario("Maria Docente", "docente@universidad.edu", "docente123", Rol.DOCENTE));

                // Salas
                salaService.registrar(new Sala("Aula Magna", "Conferencias", 120, "Edificio Central, Piso 1"));
                salaService.registrar(new Sala("Lab Computación", "Laboratorio", 30, "Edificio Tecnológico, Piso 2"));
                salaService.registrar(new Sala("Sala de Reuniones", "Reunión", 10, "Biblioteca, Piso 3"));

                System.out.println("Semillero ejecutado correctamente.");
            }
        } catch (Exception e) {
            System.err.println("Advertencia al sembrar base de datos: " + e.getMessage());
        }
    }
}
