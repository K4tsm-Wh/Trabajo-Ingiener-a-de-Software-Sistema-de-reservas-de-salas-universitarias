package com.universidad.reservas;

import com.universidad.reservas.exception.ConflictException;
import com.universidad.reservas.exception.UnauthorizedException;
import com.universidad.reservas.exception.ValidationException;
import com.universidad.reservas.model.*;
import com.universidad.reservas.repository.*;
import com.universidad.reservas.service.*;
import com.universidad.reservas.util.HibernateUtil;
import org.junit.jupiter.api.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ReservaSistemaTest {

    private UsuarioRepository usuarioRepository;
    private SalaRepository salaRepository;
    private ReservaRepository reservaRepository;

    private UsuarioService usuarioService;
    private SalaService salaService;
    private ReservaService reservaService;

    private Usuario admin;
    private Usuario estudiante1;
    private Usuario estudiante2;
    private Sala salaConferencias;
    private Sala salaEstudio;

    @BeforeAll
    public void setupAll() {
        // Habilitar H2 para pruebas automatizadas
        HibernateUtil.setUseH2(true);

        usuarioRepository = new UsuarioRepositoryImpl();
        salaRepository = new SalaRepositoryImpl();
        reservaRepository = new ReservaRepositoryImpl();

        usuarioService = new UsuarioServiceImpl(usuarioRepository);
        salaService = new SalaServiceImpl(salaRepository);
        reservaService = new ReservaServiceImpl(reservaRepository, usuarioRepository, salaRepository);
    }

    @BeforeEach
    public void setupEach() {
        // Cerrar y recrear el esquema de base de datos de H2 para asegurar aislamiento
        HibernateUtil.shutdown();
        HibernateUtil.setUseH2(true);

        // Registrar datos semilla
        admin = usuarioService.registrar(new Usuario("Admin Principal", "admin@test.com", "admin123", Rol.ADMINISTRADOR));
        estudiante1 = usuarioService.registrar(new Usuario("Juan Estudiante", "juan@test.com", "juan123", Rol.ESTUDIANTE));
        estudiante2 = usuarioService.registrar(new Usuario("Maria Docente", "maria@test.com", "maria123", Rol.DOCENTE));

        salaConferencias = salaService.registrar(new Sala("Sala de Conferencias", "Conferencias", 50, "Edificio A, Piso 1"));
        salaEstudio = salaService.registrar(new Sala("Sala de Estudio", "Estudio", 4, "Biblioteca, Piso 2"));
    }

    @AfterAll
    public void tearDown() {
        HibernateUtil.shutdown();
    }

    @Test
    @Order(1)
    @DisplayName("Caso 1: Registrar y Login de Usuarios con Roles Diferenciados")
    public void testRegistrarYLogin() {
        // Validar registro
        Usuario nuevo = new Usuario("Pedro Estudiante", "pedro@test.com", "pedro123", Rol.ESTUDIANTE);
        Usuario guardado = usuarioService.registrar(nuevo);
        assertNotNull(guardado.getId());
        assertEquals("Pedro Estudiante", guardado.getNombre());

        // Validar restricción de correo duplicado
        assertThrows(ConflictException.class, () -> {
            usuarioService.registrar(new Usuario("Pedro Clon", "pedro@test.com", "otro", Rol.ESTUDIANTE));
        });

        // Validar login exitoso
        Usuario logged = usuarioService.login("pedro@test.com", "pedro123");
        assertNotNull(logged);
        assertEquals(Rol.ESTUDIANTE, logged.getRol());

        // Validar credenciales incorrectas
        assertThrows(UnauthorizedException.class, () -> {
            usuarioService.login("pedro@test.com", "incorrecta");
        });
    }

    @Test
    @Order(2)
    @DisplayName("Caso 2: Listar Salas y Consultar Disponibilidad de Salas")
    public void testListarSalasYDisponibilidad() {
        List<Sala> todas = salaService.listarTodas();
        assertEquals(2, todas.size());

        LocalDate manana = LocalDate.now().plusDays(1);
        LocalTime start = LocalTime.of(10, 0);
        LocalTime end = LocalTime.of(12, 0);

        // Crear una reserva activa en la Sala de Conferencias
        reservaService.crearReserva(estudiante1.getId(), salaConferencias.getId(), manana, start, end);

        // Consultar disponibilidad en ese bloque exacto
        List<Sala> disponibles = reservaService.consultarSalasDisponibles(manana, LocalTime.of(10, 30), LocalTime.of(11, 30));
        
        // Sala de Conferencias NO debe estar disponible; Sala de Estudio SÍ
        assertFalse(disponibles.stream().anyMatch(s -> s.getId().equals(salaConferencias.getId())));
        assertTrue(disponibles.stream().anyMatch(s -> s.getId().equals(salaEstudio.getId())));
    }

    @Test
    @Order(3)
    @DisplayName("Caso 3: Validaciones al Crear Reserva (Futura y Rango Válido)")
    public void testCrearReservaValidaciones() {
        LocalDate hoy = LocalDate.now();
        LocalDate ayer = hoy.minusDays(1);

        // 1. Validar que la fecha sea futura (no pasada)
        assertThrows(ValidationException.class, () -> {
            reservaService.crearReserva(estudiante1.getId(), salaConferencias.getId(), ayer, LocalTime.of(10, 0), LocalTime.of(12, 0));
        });

        // 2. Validar que la hora inicio sea anterior a la de fin
        assertThrows(ValidationException.class, () -> {
            reservaService.crearReserva(estudiante1.getId(), salaConferencias.getId(), hoy.plusDays(1), LocalTime.of(12, 0), LocalTime.of(10, 0));
        });

        // 3. Validar que la hora inicio sea en el futuro si es hoy
        assertThrows(ValidationException.class, () -> {
            reservaService.crearReserva(estudiante1.getId(), salaConferencias.getId(), hoy, LocalTime.of(0, 0), LocalTime.of(1, 0));
        });
    }

    @Test
    @Order(4)
    @DisplayName("Caso 4: Control Estricto de Superposición de Horarios")
    public void testSuperposicionHorarios() {
        LocalDate fecha = LocalDate.now().plusDays(2);
        LocalTime start = LocalTime.of(14, 0);
        LocalTime end = LocalTime.of(16, 0);

        // Registrar primera reserva
        Reserva res1 = reservaService.crearReserva(estudiante1.getId(), salaConferencias.getId(), fecha, start, end);
        assertNotNull(res1);

        // Intentar registrar otra exactamente igual
        assertThrows(ConflictException.class, () -> {
            reservaService.crearReserva(estudiante2.getId(), salaConferencias.getId(), fecha, start, end);
        });

        // Solapamiento parcial por la izquierda (13:30 - 14:30)
        assertThrows(ConflictException.class, () -> {
            reservaService.crearReserva(estudiante2.getId(), salaConferencias.getId(), fecha, LocalTime.of(13, 30), LocalTime.of(14, 30));
        });

        // Solapamiento parcial por la derecha (15:30 - 16:30)
        assertThrows(ConflictException.class, () -> {
            reservaService.crearReserva(estudiante2.getId(), salaConferencias.getId(), fecha, LocalTime.of(15, 30), LocalTime.of(16, 30));
        });

        // Solapamiento total interno (14:30 - 15:30)
        assertThrows(ConflictException.class, () -> {
            reservaService.crearReserva(estudiante2.getId(), salaConferencias.getId(), fecha, LocalTime.of(14, 30), LocalTime.of(15, 30));
        });

        // Solapamiento total externo (13:00 - 17:00)
        assertThrows(ConflictException.class, () -> {
            reservaService.crearReserva(estudiante2.getId(), salaConferencias.getId(), fecha, LocalTime.of(13, 0), LocalTime.of(17, 0));
        });

        // Permitir reserva adyacente anterior (12:00 - 14:00)
        assertNotNull(reservaService.crearReserva(estudiante2.getId(), salaConferencias.getId(), fecha, LocalTime.of(12, 0), LocalTime.of(14, 0)));

        // Permitir reserva adyacente posterior (16:00 - 18:00)
        assertNotNull(reservaService.crearReserva(estudiante2.getId(), salaConferencias.getId(), fecha, LocalTime.of(16, 0), LocalTime.of(18, 0)));
    }

    @Test
    @Order(5)
    @DisplayName("Caso 5: Cancelación de Reservas y Liberación de Horarios")
    public void testCancelarReserva() {
        LocalDate fecha = LocalDate.now().plusDays(2);
        LocalTime start = LocalTime.of(9, 0);
        LocalTime end = LocalTime.of(11, 0);

        Reserva res = reservaService.crearReserva(estudiante1.getId(), salaConferencias.getId(), fecha, start, end);
        
        // Estudiante 2 intenta cancelar la reserva del Estudiante 1 (Debe fallar)
        assertThrows(UnauthorizedException.class, () -> {
            reservaService.cancelarReserva(res.getId(), estudiante2.getId());
        });

        // Cancelar por el dueño
        Reserva cancelada = reservaService.cancelarReserva(res.getId(), estudiante1.getId());
        assertEquals(EstadoReserva.CANCELADA, cancelada.getEstado());

        // Como la reserva original fue cancelada, se debe permitir registrar una nueva en el mismo horario
        assertNotNull(reservaService.crearReserva(estudiante2.getId(), salaConferencias.getId(), fecha, start, end));
    }

    @Test
    @Order(6)
    @DisplayName("Caso 6: Gestión Administrativa de Estados (Aprobación/Rechazo) y Restricciones de Cancelación")
    public void testGestionAdministrativa() {
        LocalDate fecha = LocalDate.now().plusDays(3);
        Reserva res = reservaService.crearReserva(estudiante1.getId(), salaConferencias.getId(), fecha, LocalTime.of(9, 0), LocalTime.of(10, 0));

        // Intento de aprobación por un estudiante (Debe fallar)
        assertThrows(UnauthorizedException.class, () -> {
            reservaService.cambiarEstadoReserva(res.getId(), EstadoReserva.APROBADA, estudiante1.getId());
        });

        // Aprobación correcta por administrador
        Reserva aprobada = reservaService.cambiarEstadoReserva(res.getId(), EstadoReserva.APROBADA, admin.getId());
        assertEquals(EstadoReserva.APROBADA, aprobada.getEstado());

        // Cancelar la reserva
        reservaService.cancelarReserva(res.getId(), estudiante1.getId());

        // Intentar volver a aprobar la reserva que ahora está 'CANCELADA' (Debe fallar)
        assertThrows(ValidationException.class, () -> {
            reservaService.cambiarEstadoReserva(res.getId(), EstadoReserva.APROBADA, admin.getId());
        });
    }

    @Test
    @Order(7)
    @DisplayName("Caso 7: Consultar Historial y Filtrar Reservas por Parámetros")
    public void testHistorialYFiltros() {
        LocalDate fecha = LocalDate.now().plusDays(4);

        // Crear varias reservas en diferentes salas y estados
        Reserva res1 = reservaService.crearReserva(estudiante1.getId(), salaConferencias.getId(), fecha, LocalTime.of(10, 0), LocalTime.of(11, 0));
        Reserva res2 = reservaService.crearReserva(estudiante1.getId(), salaEstudio.getId(), fecha, LocalTime.of(12, 0), LocalTime.of(13, 0));
        
        // Aprobar una de ellas
        reservaService.cambiarEstadoReserva(res2.getId(), EstadoReserva.APROBADA, admin.getId());

        // Historial completo
        List<Reserva> historial = reservaService.listarHistorialCompleto();
        assertTrue(historial.size() >= 2);

        // Filtrar por sala
        List<Reserva> porSala = reservaService.filtrarReservas(salaConferencias.getId(), null, null);
        assertEquals(1, porSala.size());
        assertEquals(res1.getId(), porSala.get(0).getId());

        // Filtrar por estado
        List<Reserva> porEstado = reservaService.filtrarReservas(null, null, EstadoReserva.APROBADA);
        assertEquals(1, porEstado.size());
        assertEquals(res2.getId(), porEstado.get(0).getId());
    }

    @Test
    @Order(8)
    @DisplayName("Caso 8: Mecanismo Preventivo Automatizado Ante Peticiones Concurrentes")
    public void testPrevencionConcurrencia() throws InterruptedException {
        LocalDate fecha = LocalDate.now().plusDays(5);
        LocalTime start = LocalTime.of(15, 0);
        LocalTime end = LocalTime.of(16, 0);

        int numeroDeHilos = 8;
        ExecutorService executor = Executors.newFixedThreadPool(numeroDeHilos);
        CountDownLatch latchInicio = new CountDownLatch(1);
        
        AtomicInteger exitos = new AtomicInteger(0);
        AtomicInteger colisiones = new AtomicInteger(0);
        AtomicInteger otrosErrores = new AtomicInteger(0);

        for (int i = 0; i < numeroDeHilos; i++) {
            executor.submit(() -> {
                try {
                    // Esperar la señal de inicio simultáneo
                    latchInicio.await();
                    reservaService.crearReserva(estudiante1.getId(), salaConferencias.getId(), fecha, start, end);
                    exitos.incrementAndGet();
                } catch (ConflictException e) {
                    colisiones.incrementAndGet();
                } catch (Exception e) {
                    otrosErrores.incrementAndGet();
                    e.printStackTrace();
                }
            });
        }

        // Señal para que todos los hilos ataquen al mismo tiempo
        latchInicio.countDown();
        executor.shutdown();
        boolean terminado = executor.awaitTermination(6, TimeUnit.SECONDS);

        assertTrue(terminado, "Las tareas concurrentes tardaron demasiado tiempo.");
        
        // Exactamente una solicitud de reserva debe completarse con éxito.
        // Las restantes 7 deben ser rechazadas preventivamente con ConflictException.
        assertEquals(1, exitos.get(), "Exactamente una reserva debió persistirse.");
        assertEquals(numeroDeHilos - 1, colisiones.get(), "El resto de los hilos debió fallar por conflicto de horario.");
        assertEquals(0, otrosErrores.get(), "No debió ocurrir ningún otro tipo de error.");
    }
}
