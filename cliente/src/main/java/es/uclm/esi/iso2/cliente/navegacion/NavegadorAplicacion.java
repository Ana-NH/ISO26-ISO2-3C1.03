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

import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;

public class NavegadorAplicacion {

    private static final String TARJETA_INICIO_SESION = "inicio-sesion";
    private static final String TARJETA_GESTION_PACIENTES = "gestion-pacientes";
    private static final String TARJETA_CONFIGURACION_PARAMETROS = "configuracion-parametros";

    private final CardLayout gestorTarjetas;
    private final JPanel panelPrincipal;
    private final Map<Rol, String> tarjetasPorRol;
    private final JPanel areaAdministrativa;
    private final JPanel areaAdministrador;
    private String tarjetaActual;
    private Runnable alSalirGestionPacientes;
    private Runnable alSalirConfiguracionParametros;

    public NavegadorAplicacion(VistaInicioSesion vistaInicioSesion) {
        gestorTarjetas = new CardLayout();
        panelPrincipal = new JPanel(gestorTarjetas);
        tarjetasPorRol = new EnumMap<>(Rol.class);
        panelPrincipal.add(vistaInicioSesion, TARJETA_INICIO_SESION);
        areaAdministrativa = crearDestinoInicial(Rol.ADMINISTRATIVO);
        areaAdministrador = crearDestinoInicial(Rol.ADMINISTRADOR);

        for (Rol rol : Rol.values()) {
            String nombreTarjeta = "destino-" + rol.name();
            JPanel destino;
            if (rol == Rol.ADMINISTRATIVO) {
                destino = areaAdministrativa;
            } else if (rol == Rol.ADMINISTRADOR) {
                destino = areaAdministrador;
            } else {
                destino = crearDestinoInicial(rol);
            }
            panelPrincipal.add(destino, nombreTarjeta);
            tarjetasPorRol.put(rol, nombreTarjeta);
        }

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
        JPanel acciones = new JPanel();
        acciones.setOpaque(false);
        acciones.add(gestionarPacientes);
        areaAdministrativa.add(acciones, BorderLayout.SOUTH);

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
        JPanel acciones = new JPanel();
        acciones.setOpaque(false);
        acciones.add(configurarParametros);
        areaAdministrador.add(acciones, BorderLayout.SOUTH);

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

    private void mostrarTarjeta(String nombreTarjeta) {
        if (TARJETA_GESTION_PACIENTES.equals(tarjetaActual) && !TARJETA_GESTION_PACIENTES.equals(nombreTarjeta)) {
            alSalirGestionPacientes.run();
        }
        if (TARJETA_CONFIGURACION_PARAMETROS.equals(tarjetaActual)
                && !TARJETA_CONFIGURACION_PARAMETROS.equals(nombreTarjeta)) {
            alSalirConfiguracionParametros.run();
        }
        gestorTarjetas.show(panelPrincipal, nombreTarjeta);
        tarjetaActual = nombreTarjeta;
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