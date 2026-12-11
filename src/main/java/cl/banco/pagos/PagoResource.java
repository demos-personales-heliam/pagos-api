package cl.banco.pagos;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

// ================================================================================================================
// RAMA defecto/monto-texto · DEFECTO INTRODUCIDO A PROPÓSITO PARA LA DEMO.
//
// Qué pasó: un cambio "menor" en salida() envía el monto como TEXTO ("150000") en vez de NÚMERO (150000), con la
// idea de "no perder decimales". El contrato 2.0.0 NO cambió: sigue diciendo que monto es type: number.
//
// Quién lo detecta: la VERIFICACIÓN DEL PROVIDER (src/test/karate/contrato). Karate compara cada respuesta con la
// plantilla generada desde el contrato aprobado (esquemas.Pago → monto: #number) y falla con
// "$.monto · not a number" en las 3 operaciones que devuelven un Pago: obtenerPago, listarPagos y crearPago.
//
// Quién NO lo ve: las unitarias (prueban el repositorio, no lo que sale por la API) y las de componente (revisan
// reglas de negocio: estados, códigos de error, saldo; y todas se siguen cumpliendo). La API "funciona", pero ya
// no cumple el contrato: cualquier consumer que lea monto como número se rompe..
//
// De quién es la falla: del provider. Si se quiere monto como texto, eso es un contrato 3.0.0 (rompe) y pasa por
// el chequeo del contrato y por Gobierno; no puede entrar como un cambio interno. Busca "❌" para ver el error.
//
// Nota: si el diff del PR muestra el cambio del 422 (Response.status(422)), ese NO es parte del defecto: es un
// arreglo técnico que también está en main.
// ================================================================================================================

/**
 * Implementación del contrato pagos-api 2.1.0 (apis/pagos-api/2.1.0.yaml en el repositorio contratos-api).
 * Operaciones: listarPagos, crearPago y obtenerPago..
 */
@Path("/pagos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PagoResource {

    private static final Set<String> MONEDAS = Set.of("CLP", "USD");
    private static final Set<String> ESTADOS = Set.of("PENDIENTE", "APROBADO", "RECHAZADO");
    private static final Set<String> CANALES = Set.of("WEB", "APP", "SUCURSAL");
    /** Regla de negocio de la demo: ninguna cuenta tiene saldo para pagos sobre este monto. */
    private static final BigDecimal SALDO_DISPONIBLE = new BigDecimal("5000000");

    @Inject
    PagoRepositorio repositorio;

    @GET
    public Response listarPagos(@QueryParam("estado") String estado) {
        if (estado == null || !ESTADOS.contains(estado)) {
            return error(Response.Status.BAD_REQUEST, "ESTADO_INVALIDO", "El estado debe ser PENDIENTE, APROBADO o RECHAZADO");
        }
        return Response.ok(repositorio.listar(estado).stream().map(this::salida).toList()).build();
    }

    @GET
    @Path("/{id}")
    public Response obtenerPago(@PathParam("id") String id) {
        return repositorio.buscar(id)
                .map(p -> Response.ok(salida(p)).build())
                .orElseGet(() -> error(Response.Status.NOT_FOUND, "PAGO_NO_ENCONTRADO", "No existe un pago con id " + id));
    }

    @POST
    public Response crearPago(CrearPago solicitud) {
        if (solicitud == null) {
            return error(Response.Status.BAD_REQUEST, "SOLICITUD_INVALIDA", "El cuerpo de la solicitud es obligatorio");
        }
        if (solicitud.monto() == null || solicitud.monto().compareTo(BigDecimal.ZERO) <= 0) {
            return error(Response.Status.BAD_REQUEST, "MONTO_INVALIDO", "El monto debe ser mayor que cero");
        }
        if (solicitud.moneda() == null || !MONEDAS.contains(solicitud.moneda())) {
            return error(Response.Status.BAD_REQUEST, "MONEDA_INVALIDA", "La moneda debe ser CLP o USD");
        }
        if (!cuentaValida(solicitud.cuentaOrigen()) || !cuentaValida(solicitud.cuentaDestino())) {
            return error(Response.Status.BAD_REQUEST, "CUENTA_INVALIDA", "Las cuentas de origen y destino deben tener 10 dígitos");
        }
        if (solicitud.canal() != null && !CANALES.contains(solicitud.canal())) {
            return error(Response.Status.BAD_REQUEST, "CANAL_INVALIDO", "El canal debe ser WEB, APP o SUCURSAL");
        }
        if (solicitud.monto().compareTo(SALDO_DISPONIBLE) > 0) {
            // 422 no está en Response.Status: se usa el código numérico
            return Response.status(422).entity(new ErrorRespuesta("FONDOS_INSUFICIENTES", "La cuenta de origen no tiene saldo suficiente")).build();
        }
        Pago creado = repositorio.crear(solicitud);
        return Response.status(Response.Status.CREATED).entity(salida(creado)).build();
    }

    /** Lo que sale por la API. Cambio "menor": el monto se envía con formato de texto para no perder decimales. */
    private Object salida(Pago pago) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", pago.id());
        // ❌ ERROR (adrede): toPlainString() convierte el monto en texto. La API pasa de responder
        //        "monto": 150000      (número, como dice el contrato)
        //    a responder
        //        "monto": "150000"    (texto)
        //    En main esta función solo hace "return pago;" y el monto sale como número.
        //    Las tres operaciones (obtener, listar y crear) pasan por aquí: por eso fallan 3 escenarios del contrato.
        json.put("monto", pago.monto().toPlainString());
        json.put("moneda", pago.moneda());
        json.put("estado", pago.estado());
        json.put("creadoEn", pago.creadoEn());
        return json;
    }

    private static Response error(Response.Status estado, String codigo, String mensaje) {
        return Response.status(estado).entity(new ErrorRespuesta(codigo, mensaje)).build();
    }

    private static boolean cuentaValida(String cuenta) {
        return cuenta != null && cuenta.matches("\\d{10}");
    }
}
