package es.uclm.esi.iso2.aplicacion;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.Optional;

import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.integracion.IdentidadPaciente;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/** Una ventana. Los contratos anteriores a CU18 se comprueban en cada llamada. */
final class SesionEscritorio implements GestionSesiones {
    private final ServicioSesiones servidor;
    private volatile String referencia;

    SesionEscritorio(ServicioSesiones servidor) {
        this.servidor = servidor;
    }

    @Override
    public synchronized Optional<SesionAutenticadaDto> abrirSesion(String dni, String clave) {
        if (referencia != null) {
            throw new IllegalStateException("Ya hay una sesión abierta");
        }
        var resultado = servidor.abrirSesion(dni, clave);
        resultado.ifPresent(sesion -> referencia = sesion.referencia());
        return resultado;
    }

    @Override
    public synchronized void cerrarSesion(String id) {
        servidor.cerrarSesion(id);
        if (id.equals(referencia)) {
            referencia = null;
        }
    }

    Optional<String> medico() {
        return servidor.admitirMedico(referencia);
    }

    Optional<IdentidadPaciente.Principal> paciente() {
        return servidor.admitirPaciente(referencia);
    }

    <T> T proteger(Class<T> contrato, Rol rol, T servicio) {
        return contrato.cast(Proxy.newProxyInstance(contrato.getClassLoader(), new Class<?>[]{contrato},
                (proxy, metodo, argumentos) -> {
                    if (!servidor.admiteRol(referencia, rol)) {
                        throw new SecurityException("Operación no autorizada");
                    }
                    try {
                        return metodo.invoke(servicio, argumentos);
                    } catch (InvocationTargetException error) {
                        throw error.getCause();
                    }
                }));
    }
}
