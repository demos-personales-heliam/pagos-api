package cl.banco.pagos;

import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Almacén en memoria. Los datos iniciales coinciden con los ejemplos del contrato. */
@ApplicationScoped
public class PagoRepositorio {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    private final Map<String, Pago> pagos = new ConcurrentHashMap<>();
    private final AtomicInteger secuencia = new AtomicInteger(100);

    public PagoRepositorio() {
        guardar(new Pago("pag-001", new BigDecimal("150000"), "CLP", "APROBADO", "2026-10-01T12:30:00Z", "WEB"));
        guardar(new Pago("pag-002", new BigDecimal("25.50"), "USD", "PENDIENTE", "2026-10-02T09:15:00Z", "APP"));
        guardar(new Pago("pag-003", new BigDecimal("8900"), "CLP", "APROBADO", "2026-10-03T17:45:00Z", "SUCURSAL"));
    }

    public Optional<Pago> buscar(String id) {
        return Optional.ofNullable(pagos.get(id));
    }

    public List<Pago> listar(String estado) {
        return pagos.values().stream()
                .filter(p -> p.estado().equals(estado))
                .sorted(Comparator.comparing(Pago::id))
                .toList();
    }

    public Pago crear(CrearPago solicitud) {
        String id = "pag-" + secuencia.getAndIncrement();
        String ahora = ZonedDateTime.now(ZoneOffset.UTC).format(FECHA);
        Pago nuevo = new Pago(id, solicitud.monto(), solicitud.moneda(), "PENDIENTE", ahora, solicitud.canal());
        guardar(nuevo);
        return nuevo;
    }

    private void guardar(Pago pago) {
        pagos.put(pago.id(), pago);
    }
}
