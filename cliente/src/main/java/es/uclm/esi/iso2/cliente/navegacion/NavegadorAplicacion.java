package es.uclm.esi.iso2.cliente.navegacion;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera;
import es.uclm.esi.iso2.cliente.vista.VistaInformesOperativos;
import es.uclm.esi.iso2.cliente.vista.VistaEstadisticasGlobales;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.cliente.vista.VistaHistorialPruebasPaciente;
import es.uclm.esi.iso2.contratos.HistorialPruebasPaciente;

public class NavegadorAplicacion {

    private static final String TARJETA_INICIO_SESION = "inicio-sesion";
    private static final String TARJETA_GESTION_PACIENTES = "gestion-pacientes";
    private static final String TARJETA_GESTION_AGENDAS = "gestion-agendas";
    private static final String TARJETA_GESTION_CITAS = "gestion-citas";
    private static final String TARJETA_GESTION_LISTAS_ESPERA = "gestion-listas-espera";
    private static final String TARJETA_INFORMES_OPERATIVOS = "informes-operativos";
    private static final String TARJETA_ESTADISTICAS_GLOBALES = "estadisticas-globales";
    private static final String TARJETA_CITAS_PACIENTE = "citas-paciente";
    private static final String TARJETA_NOTIFICACIONES_PACIENTE = "notificaciones-paciente";
    private static final String TARJETA_SEGUIMIENTOS_PACIENTE = "seguimientos-paciente";
    private static final String TARJETA_INCIDENCIAS_ENCUESTAS = "incidencias-encuestas-paciente";
    private static final String TARJETA_HISTORIAL_PRUEBAS = "historial-pruebas-paciente";
    private static final String TARJETA_CONFIGURACION_PARAMETROS = "configuracion-parametros";
    private static final String TARJETA_GESTION_INTEGRACIONES = "gestion-integraciones";
    private static final String TARJETA_ROLES_PERMISOS = "roles-permisos";
    private static final String TARJETA_AUDITORIA = "auditoria";
    private static final String TARJETA_SOLICITUD_PRUEBA_DIAGNOSTICA = "solicitud-prueba-diagnostica";
    private static final String TARJETA_SEGUIMIENTO_PERIODICO = "seguimiento-periodico";
    private static final String TARJETA_REALIZACION_PRUEBAS = "realizacion-pruebas";
    private static final String TARJETA_INFORMES_IMAGENES = "informes-imagenes";
    private static final String TARJETA_CONSULTA_SOLICITUDES_AGENDAS = "consulta-solicitudes-agendas";
    private static final String TARJETA_ESTADISTICAS_MEDICO = "estadisticas-medico";

    private final CardLayout gestorTarjetas;
    private final JPanel panelPrincipal;
    private final Map<Rol, String> tarjetasPorRol;
    private final Map<Rol, JPanel> areasPorRol = new EnumMap<>(Rol.class);
    private final JPanel areaAdministrativa;
    private final JPanel accionesAdministrativo = new JPanel(new java.awt.GridLayout(0, 2, 6, 6));
    private final JPanel areaAdministrador;
    private final JPanel accionesAdministrador = new JPanel(new java.awt.GridLayout(0, 2, 6, 6));
    private final JPanel areaMedica;
    private final JPanel accionesMedico = new JPanel(new java.awt.GridLayout(0, 2, 6, 6));
    private final JPanel accionesPaciente = new JPanel(new java.awt.GridLayout(0, 2, 6, 6));
    private String tarjetaActual;
    private Runnable alSalirGestionPacientes;
    private Runnable alSalirGestionAgendas;
    private Runnable alSalirGestionCitas;
    private Runnable alSalirGestionListasEspera;
    private Runnable actualizarOpcionListasEspera;
    private Runnable alSalirInformesOperativos;
    private Runnable actualizarOpcionInformesOperativos;
    private Runnable alSalirEstadisticasGlobales;
    private Runnable actualizarOpcionEstadisticasGlobales;
    private Runnable alSalirCitasPaciente;
    private Runnable alSalirNotificacionesPaciente;
    private Runnable actualizarOpcionNotificaciones;
    private Runnable alSalirSeguimientosPaciente;
    private Runnable actualizarOpcionSeguimientos;
    private Runnable alSalirIncidenciasEncuestas;
    private Runnable actualizarOpcionIncidenciasEncuestas;
    private Runnable alSalirHistorialPruebas;
    private Runnable alSalirConfiguracionParametros;
    private Runnable alSalirGestionIntegraciones;
    private Runnable alSalirRolesPermisos;
    private Runnable alSalirAuditoria;
    private Runnable alSalirSolicitudPruebaDiagnostica;
    private Runnable alSalirSeguimiento;
    private Runnable actualizarOpcionSeguimiento;
    private Runnable alSalirRealizacion;
    private Runnable actualizarOpcionRealizacion;
    private Runnable alSalirInformes;
    private Runnable actualizarOpcionInformes;
    private Runnable alSalirConsulta;
    private Runnable actualizarOpcionConsulta;
    private Runnable alSalirEstadisticasMedico;
    private Runnable actualizarOpcionEstadisticasMedico;

    public NavegadorAplicacion(VistaInicioSesion vistaInicioSesion) {
        gestorTarjetas = new CardLayout();
        panelPrincipal = new JPanel(gestorTarjetas);
        tarjetasPorRol = new EnumMap<>(Rol.class);
        panelPrincipal.add(vistaInicioSesion, TARJETA_INICIO_SESION);
        areaAdministrativa = crearDestinoInicial(Rol.ADMINISTRATIVO);
        accionesAdministrativo.setOpaque(false);
        areaAdministrativa.add(accionesAdministrativo, BorderLayout.SOUTH);
        areaAdministrador = crearDestinoInicial(Rol.ADMINISTRADOR);
        accionesAdministrador.setOpaque(false);
        areaAdministrador.add(accionesAdministrador, BorderLayout.SOUTH);
        areaMedica = crearDestinoInicial(Rol.MEDICO);
        accionesMedico.setOpaque(false);
        areaMedica.add(accionesMedico, BorderLayout.SOUTH);

        for (Rol rol : Rol.values()) {
            String nombreTarjeta = "destino-" + rol.name();
            JPanel destino;
            if (rol == Rol.ADMINISTRATIVO) {
                destino = areaAdministrativa;
            } else if (rol == Rol.ADMINISTRADOR) {
                destino = areaAdministrador;
            } else if (rol == Rol.MEDICO) {
                destino = areaMedica;
            } else {
                destino = crearDestinoInicial(rol);
            }
            panelPrincipal.add(destino, nombreTarjeta);
            tarjetasPorRol.put(rol, nombreTarjeta);
            areasPorRol.put(rol, destino);
        }
        accionesPaciente.setOpaque(false);
        areasPorRol.get(Rol.PACIENTE).add(accionesPaciente, BorderLayout.SOUTH);

        mostrarInicioSesion();
    }

    public JPanel getPanelPrincipal() {
        return panelPrincipal;
    }

    public void mostrarInicioSesion() {
        mostrarTarjeta(TARJETA_INICIO_SESION);
    }

    public boolean mostrarVistaSegunRol(Rol rol) {
        String nombreTarjeta = tarjetasPorRol.get(rol);
        if (nombreTarjeta == null) {
            return false;
        }
        mostrarTarjeta(nombreTarjeta);
        return true;
    }

    public void registrarCierreSesion(Runnable cerrar) {
        areasPorRol.values().forEach(area -> {
            JButton boton = new JButton("Cerrar sesión");
            boton.addActionListener(evento -> cerrar.run());
            JPanel cabecera = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.TRAILING));
            cabecera.add(boton);
            area.add(cabecera, BorderLayout.NORTH);
        });
    }

    public void registrarCitasPaciente(JPanel vista, BooleanSupplier accesoPaciente,
            Runnable alEntrar, Runnable alSalir, Runnable cerrarSesion) {
        if (alSalirCitasPaciente != null) {
            throw new IllegalStateException("Mis citas ya está registrada");
        }
        alSalirCitasPaciente = Objects.requireNonNull(alSalir);
        JButton entrar = new JButton("Mis citas");
        entrar.addActionListener(evento -> {
            if (tarjetasPorRol.get(Rol.PACIENTE).equals(tarjetaActual) && accesoPaciente.getAsBoolean()) {
                mostrarTarjeta(TARJETA_CITAS_PACIENTE);
                alEntrar.run();
            }
        });
        accionesPaciente.add(entrar);

        JButton volver = new JButton("Volver al área del paciente");
        volver.addActionListener(evento -> {
            if (TARJETA_CITAS_PACIENTE.equals(tarjetaActual) && accesoPaciente.getAsBoolean()) {
                mostrarVistaSegunRol(Rol.PACIENTE);
            }
        });
        JButton cerrar = new JButton("Cerrar sesión");
        cerrar.addActionListener(evento -> cerrarSesion.run());
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.add(volver, BorderLayout.WEST);
        cabecera.add(cerrar, BorderLayout.EAST);
        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.add(cabecera, BorderLayout.NORTH);
        tarjeta.add(vista, BorderLayout.CENTER);
        panelPrincipal.add(tarjeta, TARJETA_CITAS_PACIENTE);
    }

    /** Registra en el EDT la tarjeta CU02 con el cierre de sesión común. */
    public void registrarNotificacionesPaciente(JPanel vista, BooleanSupplier accesoPaciente,
            Runnable alEntrar, Runnable alSalir, Runnable cerrarSesion) {
        if (alSalirNotificacionesPaciente != null) {
            throw new IllegalStateException("Notificaciones ya está registrada");
        }
        Objects.requireNonNull(vista);
        Objects.requireNonNull(accesoPaciente);
        Objects.requireNonNull(alEntrar);
        Objects.requireNonNull(cerrarSesion);
        alSalirNotificacionesPaciente = Objects.requireNonNull(alSalir);

        actualizarOpcionNotificaciones = agregarTarjetaConsultaPaciente(TARJETA_NOTIFICACIONES_PACIENTE,
                "Notificaciones", vista, accesoPaciente, alEntrar, cerrarSesion);
    }

    /** Registra en el EDT la consulta CU05 con el cierre de sesión común. */
    public void registrarConsultaSeguimientoPaciente(JPanel vista, BooleanSupplier accesoPaciente,
            Runnable alEntrar, Runnable alSalir, Runnable cerrarSesion) {
        if (alSalirSeguimientosPaciente != null) {
            throw new IllegalStateException("Seguimientos ya está registrada");
        }
        Objects.requireNonNull(vista);
        Objects.requireNonNull(accesoPaciente);
        Objects.requireNonNull(alEntrar);
        Objects.requireNonNull(cerrarSesion);
        alSalirSeguimientosPaciente = Objects.requireNonNull(alSalir);

        actualizarOpcionSeguimientos = agregarTarjetaConsultaPaciente(TARJETA_SEGUIMIENTOS_PACIENTE,
                "Seguimientos", vista, accesoPaciente, alEntrar, cerrarSesion);
    }

    /** Registra en el EDT la pantalla CU04 con el cierre de sesión común. */
    public void registrarIncidenciasEncuestasPaciente(JPanel vista, BooleanSupplier accesoPaciente,
            Runnable alEntrar, Runnable alSalir, Runnable cerrarSesion) {
        if (alSalirIncidenciasEncuestas != null) {
            throw new IllegalStateException("Incidencias y encuestas ya está registrada");
        }
        Objects.requireNonNull(vista);
        Objects.requireNonNull(accesoPaciente);
        Objects.requireNonNull(alEntrar);
        Objects.requireNonNull(cerrarSesion);
        alSalirIncidenciasEncuestas = Objects.requireNonNull(alSalir);

        actualizarOpcionIncidenciasEncuestas = agregarTarjetaConsultaPaciente(
                TARJETA_INCIDENCIAS_ENCUESTAS,
                "Incidencias y encuestas", vista, accesoPaciente, alEntrar, cerrarSesion);
    }

    private Runnable agregarTarjetaConsultaPaciente(String nombreTarjeta, String titulo, JPanel vista,
            BooleanSupplier accesoPaciente, Runnable alEntrar, Runnable cerrarSesion) {
        String tarjetaPaciente = tarjetasPorRol.get(Rol.PACIENTE);
        BooleanSupplier entradaDisponible = () -> tarjetaPaciente.equals(tarjetaActual) && accesoPaciente.getAsBoolean();
        JButton entrar = new JButton(titulo);
        entrar.addActionListener(evento -> {
            if (entradaDisponible.getAsBoolean()) {
                mostrarTarjeta(nombreTarjeta);
                alEntrar.run();
            }
        });
        accionesPaciente.add(entrar);
        Runnable actualizarOpcion = () -> entrar.setVisible(entradaDisponible.getAsBoolean());
        actualizarOpcion.run();

        JButton cerrar = new JButton("Cerrar sesión");
        cerrar.addActionListener(evento -> {
            if (nombreTarjeta.equals(tarjetaActual)) {
                cerrarSesion.run();
            }
        });
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.add(cerrar, BorderLayout.EAST);
        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.add(cabecera, BorderLayout.NORTH);
        tarjeta.add(vista, BorderLayout.CENTER);
        panelPrincipal.add(tarjeta, nombreTarjeta);
        return actualizarOpcion;
    }

    /** Registra en el EDT la pantalla CU03 y sus acciones de entrada y salida. */
    public void registrarHistorialPruebasPaciente(JPanel vista, BooleanSupplier accesoPaciente,
            Runnable alEntrar, Runnable alSalir) {
        if (alSalirHistorialPruebas != null) {
            throw new IllegalStateException("El historial de pruebas ya está registrado");
        }
        Objects.requireNonNull(vista);
        Objects.requireNonNull(accesoPaciente);
        Objects.requireNonNull(alEntrar);
        alSalirHistorialPruebas = Objects.requireNonNull(alSalir);

        JButton entrar = new JButton("Historial de pruebas");
        entrar.addActionListener(evento -> {
            if (tarjetasPorRol.get(Rol.PACIENTE).equals(tarjetaActual) && accesoPaciente.getAsBoolean()) {
                mostrarTarjeta(TARJETA_HISTORIAL_PRUEBAS);
                alEntrar.run();
            }
        });
        accionesPaciente.add(entrar);

        JButton volver = new JButton("Volver al área del paciente");
        volver.addActionListener(evento -> {
            if (TARJETA_HISTORIAL_PRUEBAS.equals(tarjetaActual)) {
                if (accesoPaciente.getAsBoolean()) {
                    mostrarVistaSegunRol(Rol.PACIENTE);
                } else {
                    mostrarInicioSesion();
                }
            }
        });
        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.add(volver);
        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.setBackground(Color.WHITE);
        tarjeta.add(cabecera, BorderLayout.NORTH);
        tarjeta.add(vista, BorderLayout.CENTER);
        panelPrincipal.add(tarjeta, TARJETA_HISTORIAL_PRUEBAS);
    }

    /** Registra en el EDT la pantalla CU12 y sus acciones de entrada y salida. */
    public void registrarGestionPacientes(JPanel vista, BooleanSupplier accesoAdministrativo,
            Runnable alEntrar, Runnable alSalir) {
        if (alSalirGestionPacientes != null) {
            throw new IllegalStateException("La gestión de pacientes ya está registrada");
        }
        Objects.requireNonNull(vista);
        Objects.requireNonNull(accesoAdministrativo);
        Objects.requireNonNull(alEntrar);
        alSalirGestionPacientes = Objects.requireNonNull(alSalir);

        JButton gestionarPacientes = new JButton("Gestionar pacientes");
        gestionarPacientes.addActionListener(evento -> {
            if (tarjetasPorRol.get(Rol.ADMINISTRATIVO).equals(tarjetaActual) && accesoAdministrativo.getAsBoolean()) {
                alEntrar.run();
                mostrarTarjeta(TARJETA_GESTION_PACIENTES);
            }
        });
        accionesAdministrativo.add(gestionarPacientes);

        JButton volver = new JButton("Volver al área administrativa");
        volver.addActionListener(evento -> {
            if (TARJETA_GESTION_PACIENTES.equals(tarjetaActual)) {
                if (accesoAdministrativo.getAsBoolean()) {
                    mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
                } else {
                    mostrarInicioSesion();
                }
            }
        });
        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.add(volver);
        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.setBackground(Color.WHITE);
        tarjeta.add(cabecera, BorderLayout.NORTH);
        tarjeta.add(vista, BorderLayout.CENTER);
        panelPrincipal.add(tarjeta, TARJETA_GESTION_PACIENTES);
    }

    /** Registra en el EDT la pantalla CU14 y sus acciones de entrada y salida. */
    public void registrarGestionAgendas(
            JPanel vista,
            BooleanSupplier accesoAdministrativo,
            Runnable alEntrar,
            Runnable alSalir) {

        if (alSalirGestionAgendas != null) {
            throw new IllegalStateException(
                    "La gestión de agendas ya está registrada");
        }

        Objects.requireNonNull(vista);
        Objects.requireNonNull(accesoAdministrativo);
        Objects.requireNonNull(alEntrar);

        alSalirGestionAgendas = Objects.requireNonNull(alSalir);

        JButton gestionarAgendas = new JButton("Gestionar agendas");

        gestionarAgendas.addActionListener(evento -> {

            if (tarjetasPorRol.get(Rol.ADMINISTRATIVO)
                    .equals(tarjetaActual)
                    && accesoAdministrativo.getAsBoolean()) {

                alEntrar.run();
                mostrarTarjeta(TARJETA_GESTION_AGENDAS);
            }
        });

        accionesAdministrativo.add(gestionarAgendas);

        JButton volver = new JButton("Volver al área administrativa");

        volver.addActionListener(evento -> {

            if (TARJETA_GESTION_AGENDAS.equals(tarjetaActual)) {

                if (accesoAdministrativo.getAsBoolean()) {

                    mostrarVistaSegunRol(Rol.ADMINISTRATIVO);

                } else {

                    mostrarInicioSesion();
                }
            }
        });

        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.add(volver);

        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.setBackground(Color.WHITE);

        tarjeta.add(cabecera, BorderLayout.NORTH);
        tarjeta.add(vista, BorderLayout.CENTER);

        panelPrincipal.add(tarjeta, TARJETA_GESTION_AGENDAS);
    }

    /** Registra en el EDT la pantalla CU13 y sus acciones de entrada y salida. */
    public void registrarGestionCitasAdministrativas(JPanel vista, BooleanSupplier accesoAdministrativo,
            Runnable alEntrar, Runnable alSalir) {
        if (alSalirGestionCitas != null) {
            throw new IllegalStateException("La gestión de citas ya está registrada");
        }
        Objects.requireNonNull(vista);
        Objects.requireNonNull(accesoAdministrativo);
        Objects.requireNonNull(alEntrar);
        alSalirGestionCitas = Objects.requireNonNull(alSalir);

        JButton gestionarCitas = new JButton("Gestionar citas");
        gestionarCitas.addActionListener(evento -> {
            if (tarjetasPorRol.get(Rol.ADMINISTRATIVO).equals(tarjetaActual) && accesoAdministrativo.getAsBoolean()) {
                alEntrar.run();
                mostrarTarjeta(TARJETA_GESTION_CITAS);
            }
        });
        accionesAdministrativo.add(gestionarCitas);

        JButton volver = new JButton("Volver al área administrativa");
        volver.addActionListener(evento -> {
            if (TARJETA_GESTION_CITAS.equals(tarjetaActual)) {
                if (accesoAdministrativo.getAsBoolean()) {
                    mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
                } else {
                    mostrarInicioSesion();
                }
            }
        });
        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.add(volver);
        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.setBackground(Color.WHITE);
        tarjeta.add(cabecera, BorderLayout.NORTH);
        tarjeta.add(vista, BorderLayout.CENTER);
        panelPrincipal.add(tarjeta, TARJETA_GESTION_CITAS);
    }

    /** Registra en el EDT la pantalla CU15 y sus acciones de entrada y salida. */
    public void registrarGestionListasEspera(VistaGestionListasEspera vista, BooleanSupplier accesoAdministrativo,
            Runnable alEntrar, Runnable alSalir) {
        if (alSalirGestionListasEspera != null) {
            throw new IllegalStateException("La gestión de listas de espera ya está registrada");
        }
        Objects.requireNonNull(vista);
        Objects.requireNonNull(accesoAdministrativo);
        Objects.requireNonNull(alEntrar);
        alSalirGestionListasEspera = Objects.requireNonNull(alSalir);

        String tarjetaAdministrativa = tarjetasPorRol.get(Rol.ADMINISTRATIVO);
        BooleanSupplier entradaDisponible = () -> tarjetaAdministrativa.equals(tarjetaActual)
                && accesoAdministrativo.getAsBoolean();
        JButton listasEspera = new JButton("Listas de espera");
        listasEspera.addActionListener(evento -> {
            if (entradaDisponible.getAsBoolean()) {
                alEntrar.run();
                mostrarTarjeta(TARJETA_GESTION_LISTAS_ESPERA);
            }
        });
        accionesAdministrativo.add(listasEspera);
        actualizarOpcionListasEspera = () -> listasEspera.setVisible(entradaDisponible.getAsBoolean());
        actualizarOpcionListasEspera.run();

        vista.alVolver(() -> {
            if (TARJETA_GESTION_LISTAS_ESPERA.equals(tarjetaActual)) {
                if (accesoAdministrativo.getAsBoolean()) {
                    mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
                } else {
                    mostrarInicioSesion();
                }
            }
        });
        panelPrincipal.add(vista, TARJETA_GESTION_LISTAS_ESPERA);
    }

    /** Registra en el EDT la pantalla CU16 y sus acciones de entrada y salida. */
    public void registrarInformesOperativos(VistaInformesOperativos vista, BooleanSupplier disponible,
            Runnable alEntrar, Runnable alSalir) {
        if (alSalirInformesOperativos != null) {
            throw new IllegalStateException("Los informes operativos ya están registrados");
        }
        Objects.requireNonNull(vista);
        Objects.requireNonNull(disponible);
        Objects.requireNonNull(alEntrar);
        alSalirInformesOperativos = Objects.requireNonNull(alSalir);

        String tarjetaAdministrativa = tarjetasPorRol.get(Rol.ADMINISTRATIVO);
        BooleanSupplier entradaDisponible = () -> tarjetaAdministrativa.equals(tarjetaActual)
                && disponible.getAsBoolean();
        JButton informes = new JButton("Generar informes operativos");
        informes.addActionListener(evento -> {
            if (entradaDisponible.getAsBoolean()) {
                mostrarTarjeta(TARJETA_INFORMES_OPERATIVOS);
                alEntrar.run();
            }
        });
        JPanel filaInformes = new JPanel();
        filaInformes.setOpaque(false);
        filaInformes.add(informes);
        JPanel accionesConInformes = new JPanel(new BorderLayout());
        accionesConInformes.setOpaque(false);
        accionesConInformes.add(accionesAdministrativo, BorderLayout.NORTH);
        accionesConInformes.add(filaInformes, BorderLayout.SOUTH);
        areaAdministrativa.add(accionesConInformes, BorderLayout.SOUTH);
        panelPrincipal.add(vista, TARJETA_INFORMES_OPERATIVOS);
        actualizarOpcionInformesOperativos = () -> filaInformes.setVisible(entradaDisponible.getAsBoolean());
        actualizarOpcionInformesOperativos.run();
    }

    public void volverDeInformesOperativos() {
        if (TARJETA_INFORMES_OPERATIVOS.equals(tarjetaActual)) {
            mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
        }
    }

    /** Registra en el EDT la pantalla CU21 y sus acciones de entrada y salida. */
public void registrarEstadisticasGlobales(
        VistaEstadisticasGlobales vista,
        BooleanSupplier disponible,
        Runnable alEntrar,
        Runnable alSalir) {

    if (alSalirEstadisticasGlobales != null) {
        throw new IllegalStateException(
                "Las estadísticas globales ya están registradas");
    }

    Objects.requireNonNull(vista);
    Objects.requireNonNull(disponible);
    Objects.requireNonNull(alEntrar);

    alSalirEstadisticasGlobales =
            Objects.requireNonNull(alSalir);

    String tarjetaAdministrador =
            tarjetasPorRol.get(Rol.ADMINISTRADOR);

    BooleanSupplier entradaDisponible =
            () -> tarjetaAdministrador.equals(tarjetaActual)
                    && disponible.getAsBoolean();

    JButton estadisticas =
            new JButton("Estadísticas globales");

    estadisticas.addActionListener(evento -> {

        if (entradaDisponible.getAsBoolean()) {

            mostrarTarjeta(TARJETA_ESTADISTICAS_GLOBALES);

            alEntrar.run();
        }
    });

    accionesAdministrador.add(estadisticas);

    panelPrincipal.add(
            vista,
            TARJETA_ESTADISTICAS_GLOBALES);

    actualizarOpcionEstadisticasGlobales =
            () -> estadisticas.setVisible(
                    entradaDisponible.getAsBoolean());

    actualizarOpcionEstadisticasGlobales.run();
}

public void volverDeEstadisticasGlobales() {

    if (TARJETA_ESTADISTICAS_GLOBALES.equals(tarjetaActual)) {

        mostrarVistaSegunRol(Rol.ADMINISTRADOR);
    }
}

    /** Registra en el EDT la pantalla CU17 y sus acciones de entrada y salida. */
    public void registrarConfiguracionParametros(JPanel vista, BooleanSupplier accesoAdministrador,
            Runnable alEntrar, Runnable alSalir) {
        if (alSalirConfiguracionParametros != null) {
            throw new IllegalStateException("La configuración de parámetros ya está registrada");
        }
        Objects.requireNonNull(vista);
        Objects.requireNonNull(accesoAdministrador);
        Objects.requireNonNull(alEntrar);
        alSalirConfiguracionParametros = Objects.requireNonNull(alSalir);

        JButton configurarParametros = new JButton("Configurar parámetros");
        configurarParametros.addActionListener(evento -> {
            if (tarjetasPorRol.get(Rol.ADMINISTRADOR).equals(tarjetaActual) && accesoAdministrador.getAsBoolean()) {
                alEntrar.run();
                mostrarTarjeta(TARJETA_CONFIGURACION_PARAMETROS);
            }
        });
        accionesAdministrador.add(configurarParametros);

        JButton volver = new JButton("Volver al área de administrador");
        volver.addActionListener(evento -> {
            if (TARJETA_CONFIGURACION_PARAMETROS.equals(tarjetaActual)) {
                if (accesoAdministrador.getAsBoolean()) {
                    mostrarVistaSegunRol(Rol.ADMINISTRADOR);
                } else {
                    mostrarInicioSesion();
                }
            }
        });
        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.add(volver);
        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.setBackground(Color.WHITE);
        tarjeta.add(cabecera, BorderLayout.NORTH);
        tarjeta.add(vista, BorderLayout.CENTER);
        panelPrincipal.add(tarjeta, TARJETA_CONFIGURACION_PARAMETROS);
    }

    /** Registra en el EDT la pantalla CU20 y sus acciones de entrada y salida. */
    public void registrarGestionIntegraciones(
            JPanel vista, BooleanSupplier accesoAdministrador, Runnable alEntrar, Runnable alSalir) {
        if (alSalirGestionIntegraciones != null) {
            throw new IllegalStateException("La gestión de integraciones ya está registrada");
        }
        Objects.requireNonNull(vista, "vista no puede ser nula");
        Objects.requireNonNull(accesoAdministrador, "accesoAdministrador no puede ser nulo");
        Objects.requireNonNull(alEntrar, "alEntrar no puede ser nulo");
        Runnable accionSalida = Objects.requireNonNull(alSalir, "alSalir no puede ser nulo");

        JButton gestionarIntegraciones = new JButton("Gestionar integraciones");
        gestionarIntegraciones.addActionListener(evento -> {
            if (tarjetasPorRol.get(Rol.ADMINISTRADOR).equals(tarjetaActual)
                    && accesoAdministrador.getAsBoolean()) {
                alEntrar.run();
                mostrarTarjeta(TARJETA_GESTION_INTEGRACIONES);
            }
        });
        accionesAdministrador.add(gestionarIntegraciones);

        JButton volver = new JButton("Volver al área de administrador");
        volver.addActionListener(evento -> {
            if (TARJETA_GESTION_INTEGRACIONES.equals(tarjetaActual)) {
                if (accesoAdministrador.getAsBoolean()) {
                    mostrarVistaSegunRol(Rol.ADMINISTRADOR);
                } else {
                    mostrarInicioSesion();
                }
            }
        });
        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.add(volver);
        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.setBackground(Color.WHITE);
        tarjeta.add(cabecera, BorderLayout.NORTH);
        tarjeta.add(vista, BorderLayout.CENTER);

        alSalirGestionIntegraciones = accionSalida;
        panelPrincipal.add(tarjeta, TARJETA_GESTION_INTEGRACIONES);
    }

    /** Registra en el EDT la pantalla CU06 y sus acciones de entrada y salida. */
    public void registrarSolicitudPruebaDiagnostica(
            JPanel vista, BooleanSupplier accesoMedico, Runnable alEntrar, Runnable alSalir) {
        if (alSalirSolicitudPruebaDiagnostica != null) {
            throw new IllegalStateException("La solicitud de pruebas diagnósticas ya está registrada");
        }
        Objects.requireNonNull(vista);
        Objects.requireNonNull(accesoMedico);
        Objects.requireNonNull(alEntrar);
        alSalirSolicitudPruebaDiagnostica = Objects.requireNonNull(alSalir);

        JButton solicitarPrueba = new JButton("Solicitar prueba diagnóstica");
        solicitarPrueba.addActionListener(evento -> {
            if (tarjetasPorRol.get(Rol.MEDICO).equals(tarjetaActual) && accesoMedico.getAsBoolean()) {
                alEntrar.run();
                mostrarTarjeta(TARJETA_SOLICITUD_PRUEBA_DIAGNOSTICA);
            }
        });
        accionesMedico.add(solicitarPrueba);

        JButton volver = new JButton("Volver al área del médico");
        volver.addActionListener(evento -> {
            if (TARJETA_SOLICITUD_PRUEBA_DIAGNOSTICA.equals(tarjetaActual)) {
                if (accesoMedico.getAsBoolean()) {
                    mostrarVistaSegunRol(Rol.MEDICO);
                } else {
                    mostrarInicioSesion();
                }
            }
        });
        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.add(volver);
        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.setBackground(Color.WHITE);
        tarjeta.add(cabecera, BorderLayout.NORTH);
        tarjeta.add(vista, BorderLayout.CENTER);
        panelPrincipal.add(tarjeta, TARJETA_SOLICITUD_PRUEBA_DIAGNOSTICA);
    }

    /** Registra en el EDT la pantalla CU07 y sus acciones de entrada y salida. */
    public void registrarSeguimientoPeriodico(VistaSeguimientoPeriodico vista, BooleanSupplier accesoMedico,
            Runnable alEntrar, Runnable alSalir, Runnable cerrarSesion) {
        if (alSalirSeguimiento != null) {
            throw new IllegalStateException("El seguimiento periódico ya está registrado");
        }
        Objects.requireNonNull(alSalir);
        actualizarOpcionSeguimiento = registrarTarjetaMedica(TARJETA_SEGUIMIENTO_PERIODICO,
                "Prescribir seguimiento periódico", vista, accesoMedico, alEntrar, cerrarSesion);
        alSalirSeguimiento = alSalir;
    }

    /** Registra en el EDT la pantalla CU10 y sus acciones de entrada y salida. */
    public void registrarRealizacionPruebas(JPanel vista, BooleanSupplier accesoMedico,
            Runnable alEntrar, Runnable alSalir, Runnable cerrarSesion) {
        if (alSalirRealizacion != null) {
            throw new IllegalStateException("El registro de realizaciones ya está registrado");
        }
        Objects.requireNonNull(alSalir);
        actualizarOpcionRealizacion = registrarTarjetaMedica(TARJETA_REALIZACION_PRUEBAS,
                "Registrar realización de pruebas", vista, accesoMedico, alEntrar, cerrarSesion);
        alSalirRealizacion = alSalir;
    }

    public void registrarInformesImagenes(JPanel vista, BooleanSupplier accesoMedico,
            Runnable alEntrar, Runnable alSalir, Runnable cerrarSesion) {
        if (alSalirInformes != null) {
            throw new IllegalStateException("Informes e imágenes ya está registrado");
        }
        Objects.requireNonNull(alSalir);
        actualizarOpcionInformes = registrarTarjetaMedica(TARJETA_INFORMES_IMAGENES,
                "Informes e imágenes", vista, accesoMedico, alEntrar, cerrarSesion);
        alSalirInformes = alSalir;
    }

    /** Registra en el EDT la pantalla CU08 y sus acciones de entrada y salida. */
    public void registrarConsultaSolicitudesAgendas(JPanel vista, BooleanSupplier accesoMedico,
            Runnable alEntrar, Runnable alSalir, Runnable cerrarSesion) {
        if (alSalirConsulta != null) {
            throw new IllegalStateException("La consulta de solicitudes y agendas ya está registrada");
        }
        Objects.requireNonNull(alSalir);
        actualizarOpcionConsulta = registrarTarjetaMedica(TARJETA_CONSULTA_SOLICITUDES_AGENDAS,
                "Consultar solicitudes y agendas", vista, accesoMedico, alEntrar, cerrarSesion);
        alSalirConsulta = alSalir;
    }

    /** Registra en el EDT la pantalla CU11 y sus acciones de entrada y salida. */
    public void registrarEstadisticasMedico(JPanel vista, BooleanSupplier accesoMedico,
            Runnable alEntrar, Runnable alSalir, Runnable cerrarSesion) {
        if (alSalirEstadisticasMedico != null) {
            throw new IllegalStateException("Las estadísticas médicas ya están registradas");
        }
        Objects.requireNonNull(alSalir);
        actualizarOpcionEstadisticasMedico = registrarTarjetaMedica(
                TARJETA_ESTADISTICAS_MEDICO,
                "Consultar estadísticas",
                vista,
                accesoMedico,
                alEntrar,
                cerrarSesion);
        alSalirEstadisticasMedico = alSalir;
    }

    private Runnable registrarTarjetaMedica(String nombreTarjeta, String etiqueta, JPanel vista,
            BooleanSupplier accesoMedico, Runnable alEntrar, Runnable cerrarSesion) {
        Objects.requireNonNull(vista);
        Objects.requireNonNull(accesoMedico);
        Objects.requireNonNull(alEntrar);
        Objects.requireNonNull(cerrarSesion);

        String tarjetaMedica = tarjetasPorRol.get(Rol.MEDICO);
        BooleanSupplier entradaDisponible = () -> tarjetaMedica.equals(tarjetaActual) && accesoMedico.getAsBoolean();
        JButton entrar = new JButton(etiqueta);
        entrar.addActionListener(evento -> {
            if (entradaDisponible.getAsBoolean()) {
                alEntrar.run();
                mostrarTarjeta(nombreTarjeta);
            }
        });
        accionesMedico.add(entrar);
        Runnable actualizarOpcion = () -> entrar.setVisible(entradaDisponible.getAsBoolean());
        actualizarOpcion.run();

        JButton volver = new JButton("Volver al área del médico");
        volver.addActionListener(evento -> {
            if (nombreTarjeta.equals(tarjetaActual)) {
                if (accesoMedico.getAsBoolean()) {
                    mostrarVistaSegunRol(Rol.MEDICO);
                } else {
                    mostrarInicioSesion();
                }
            }
        });
        JButton cerrar = new JButton("Cerrar sesión");
        cerrar.addActionListener(evento -> {
            if (nombreTarjeta.equals(tarjetaActual)) {
                cerrarSesion.run();
            }
        });
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.add(volver, BorderLayout.WEST);
        cabecera.add(cerrar, BorderLayout.EAST);
        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.setBackground(Color.WHITE);
        tarjeta.add(cabecera, BorderLayout.NORTH);
        tarjeta.add(vista, BorderLayout.CENTER);
        panelPrincipal.add(tarjeta, nombreTarjeta);
        return actualizarOpcion;
    }

    public void registrarRolesPermisos(JPanel vista, BooleanSupplier accesoAdministrador,
            Runnable alEntrar, Runnable alSalir, Runnable cerrarSesion) {
        if (alSalirRolesPermisos != null) {
            throw new IllegalStateException("La gestión de roles y permisos ya está registrada");
        }
        Objects.requireNonNull(vista);
        Objects.requireNonNull(accesoAdministrador);
        Objects.requireNonNull(alEntrar);
        Objects.requireNonNull(cerrarSesion);
        alSalirRolesPermisos = Objects.requireNonNull(alSalir);

        JButton abrir = new JButton("Gestionar roles y permisos");
        abrir.addActionListener(evento -> {
            if (tarjetasPorRol.get(Rol.ADMINISTRADOR).equals(tarjetaActual) && accesoAdministrador.getAsBoolean()) {
                mostrarTarjeta(TARJETA_ROLES_PERMISOS);
                alEntrar.run();
            }
        });
        accionesAdministrador.add(abrir);

        JButton volver = new JButton("Volver al área de administrador");
        volver.addActionListener(evento -> {
            if (TARJETA_ROLES_PERMISOS.equals(tarjetaActual)) {
                if (accesoAdministrador.getAsBoolean()) {
                    mostrarVistaSegunRol(Rol.ADMINISTRADOR);
                } else {
                    mostrarInicioSesion();
                }
            }
        });
        JButton cerrar = new JButton("Cerrar sesión");
        cerrar.addActionListener(evento -> {
            if (TARJETA_ROLES_PERMISOS.equals(tarjetaActual)) {
                cerrarSesion.run();
            }
        });

        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.add(volver);
        cabecera.add(cerrar);
        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.setBackground(Color.WHITE);
        tarjeta.add(cabecera, BorderLayout.NORTH);
        tarjeta.add(vista, BorderLayout.CENTER);
        panelPrincipal.add(tarjeta, TARJETA_ROLES_PERMISOS);
    }

    public void registrarAuditoria(JPanel vista, BooleanSupplier disponible,
            Runnable alEntrar, Runnable alSalir, Runnable cerrarSesion) {
        if (alSalirAuditoria != null) {
            throw new IllegalStateException("La auditoría ya está registrada");
        }
        Objects.requireNonNull(vista);
        Objects.requireNonNull(disponible);
        Objects.requireNonNull(alEntrar);
        Objects.requireNonNull(cerrarSesion);
        alSalirAuditoria = Objects.requireNonNull(alSalir);

        JButton abrir = new JButton("Auditar actividades y accesos");
        abrir.addActionListener(evento -> {
            if (tarjetasPorRol.get(Rol.ADMINISTRADOR).equals(tarjetaActual) && disponible.getAsBoolean()) {
                mostrarTarjeta(TARJETA_AUDITORIA);
                alEntrar.run();
            }
        });
        accionesAdministrador.add(abrir);

        JButton volver = new JButton("Volver al área de administrador");
        volver.addActionListener(evento -> {
            if (TARJETA_AUDITORIA.equals(tarjetaActual)) {
                if (disponible.getAsBoolean()) {
                    mostrarVistaSegunRol(Rol.ADMINISTRADOR);
                } else {
                    mostrarInicioSesion();
                }
            }
        });
        JButton cerrar = new JButton("Cerrar sesión");
        cerrar.addActionListener(evento -> {
            if (TARJETA_AUDITORIA.equals(tarjetaActual)) {
                cerrarSesion.run();
            }
        });

        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.add(volver);
        cabecera.add(cerrar);
        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.setBackground(Color.WHITE);
        tarjeta.add(cabecera, BorderLayout.NORTH);
        tarjeta.add(vista, BorderLayout.CENTER);
        panelPrincipal.add(tarjeta, TARJETA_AUDITORIA);
    }

    private void mostrarTarjeta(String nombreTarjeta) {
        if (TARJETA_AUDITORIA.equals(tarjetaActual) && !TARJETA_AUDITORIA.equals(nombreTarjeta)) {
            alSalirAuditoria.run();
        }
        if (TARJETA_ROLES_PERMISOS.equals(tarjetaActual) && !TARJETA_ROLES_PERMISOS.equals(nombreTarjeta)) {
            alSalirRolesPermisos.run();
        }
        if (TARJETA_CITAS_PACIENTE.equals(tarjetaActual) && !TARJETA_CITAS_PACIENTE.equals(nombreTarjeta)) {
            alSalirCitasPaciente.run();
        }
        if (TARJETA_NOTIFICACIONES_PACIENTE.equals(tarjetaActual)
                && !TARJETA_NOTIFICACIONES_PACIENTE.equals(nombreTarjeta)) {
            alSalirNotificacionesPaciente.run();
        }
        if (TARJETA_SEGUIMIENTOS_PACIENTE.equals(tarjetaActual)
                && !TARJETA_SEGUIMIENTOS_PACIENTE.equals(nombreTarjeta)) {
            alSalirSeguimientosPaciente.run();
        }
        if (TARJETA_INCIDENCIAS_ENCUESTAS.equals(tarjetaActual)
                && !TARJETA_INCIDENCIAS_ENCUESTAS.equals(nombreTarjeta)) {
            alSalirIncidenciasEncuestas.run();
        }
        if (TARJETA_HISTORIAL_PRUEBAS.equals(tarjetaActual)
                && !TARJETA_HISTORIAL_PRUEBAS.equals(nombreTarjeta)) {
            alSalirHistorialPruebas.run();
        }
        boolean saleDeCu06 = TARJETA_SOLICITUD_PRUEBA_DIAGNOSTICA.equals(tarjetaActual)
                && !TARJETA_SOLICITUD_PRUEBA_DIAGNOSTICA.equals(nombreTarjeta);
        if (TARJETA_SEGUIMIENTO_PERIODICO.equals(tarjetaActual)
                && !TARJETA_SEGUIMIENTO_PERIODICO.equals(nombreTarjeta)) {
            alSalirSeguimiento.run();
        }
        if (TARJETA_REALIZACION_PRUEBAS.equals(tarjetaActual)
                && !TARJETA_REALIZACION_PRUEBAS.equals(nombreTarjeta)) {
            alSalirRealizacion.run();
        }
        if (TARJETA_INFORMES_IMAGENES.equals(tarjetaActual)
                && !TARJETA_INFORMES_IMAGENES.equals(nombreTarjeta)) {
            alSalirInformes.run();
        }
        if (TARJETA_CONSULTA_SOLICITUDES_AGENDAS.equals(tarjetaActual)
                && !TARJETA_CONSULTA_SOLICITUDES_AGENDAS.equals(nombreTarjeta)) {
            alSalirConsulta.run();
        }
        if (TARJETA_ESTADISTICAS_MEDICO.equals(tarjetaActual)
                && !TARJETA_ESTADISTICAS_MEDICO.equals(nombreTarjeta)) {
            alSalirEstadisticasMedico.run();
        }
        if (TARJETA_GESTION_PACIENTES.equals(tarjetaActual) && !TARJETA_GESTION_PACIENTES.equals(nombreTarjeta)) {
            alSalirGestionPacientes.run();
        }
        if (TARJETA_GESTION_AGENDAS.equals(tarjetaActual)
                && !TARJETA_GESTION_AGENDAS.equals(nombreTarjeta)) {
            alSalirGestionAgendas.run();
        }
        if (TARJETA_GESTION_CITAS.equals(tarjetaActual) && !TARJETA_GESTION_CITAS.equals(nombreTarjeta)) {
            alSalirGestionCitas.run();
        }
        if (TARJETA_GESTION_LISTAS_ESPERA.equals(tarjetaActual)
                && !TARJETA_GESTION_LISTAS_ESPERA.equals(nombreTarjeta)) {
            alSalirGestionListasEspera.run();
        }
        if (TARJETA_INFORMES_OPERATIVOS.equals(tarjetaActual)
                && !TARJETA_INFORMES_OPERATIVOS.equals(nombreTarjeta)) {
            alSalirInformesOperativos.run();
        }
        if (TARJETA_ESTADISTICAS_GLOBALES.equals(tarjetaActual)
                && !TARJETA_ESTADISTICAS_GLOBALES.equals(nombreTarjeta)) {
            alSalirEstadisticasGlobales.run();
        }
        if (TARJETA_CONFIGURACION_PARAMETROS.equals(tarjetaActual)
                && !TARJETA_CONFIGURACION_PARAMETROS.equals(nombreTarjeta)) {
            alSalirConfiguracionParametros.run();
        }
        if (TARJETA_GESTION_INTEGRACIONES.equals(tarjetaActual)
                && !TARJETA_GESTION_INTEGRACIONES.equals(nombreTarjeta)) {
            alSalirGestionIntegraciones.run();
        }
        gestorTarjetas.show(panelPrincipal, nombreTarjeta);
        tarjetaActual = nombreTarjeta;
        if (saleDeCu06) {
            alSalirSolicitudPruebaDiagnostica.run();
        }
        if (actualizarOpcionNotificaciones != null) {
            actualizarOpcionNotificaciones.run();
        }
        if (actualizarOpcionSeguimientos != null) {
            actualizarOpcionSeguimientos.run();
        }
        if (actualizarOpcionIncidenciasEncuestas != null) {
            actualizarOpcionIncidenciasEncuestas.run();
        }
        if (actualizarOpcionListasEspera != null) {
            actualizarOpcionListasEspera.run();
        }
        if (actualizarOpcionInformesOperativos != null) {
            actualizarOpcionInformesOperativos.run();
        }
        if (actualizarOpcionEstadisticasGlobales != null) {
            actualizarOpcionEstadisticasGlobales.run();
        }
        if (actualizarOpcionSeguimiento != null) {
            actualizarOpcionSeguimiento.run();
        }
        if (actualizarOpcionRealizacion != null) {
            actualizarOpcionRealizacion.run();
        }
        if (actualizarOpcionInformes != null) {
            actualizarOpcionInformes.run();
        }
        if (actualizarOpcionConsulta != null) {
            actualizarOpcionConsulta.run();
        }
        if (actualizarOpcionEstadisticasMedico != null) {
            actualizarOpcionEstadisticasMedico.run();
        }
    }

    private JPanel crearDestinoInicial(Rol rol) {
        JPanel destino = new JPanel(new BorderLayout());
        destino.setBackground(Color.WHITE);

        JLabel titulo = new JLabel("Área inicial: " + rol.name(), SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 20f));
        titulo.setForeground(new Color(31, 78, 95));
        destino.add(titulo, BorderLayout.CENTER);

        return destino;
    }
}
