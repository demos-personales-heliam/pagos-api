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

/**
 * Implementación del contrato pagos-api 2.0.0 (apis/pagos-api/2.0.0.yaml en el repositorio contratos-api).
 * Operaciones: listarPagos, crearPago y obtenerPago.
 */
@Path("/pagos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PagoResource {

    private static final Set<String> MONEDAS = Set.of("CLP", "USD");
    private static final Set<String> ESTADOS = Set.of("PENDIENTE", "APROBADO", "RECHAZADO");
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
