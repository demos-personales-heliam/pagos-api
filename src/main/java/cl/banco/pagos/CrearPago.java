package cl.banco.pagos;

import java.math.BigDecimal;

/** Cuerpo de la operación crearPago (esquema CrearPago del contrato). */
public record CrearPago(
        BigDecimal monto,
        String moneda,
        String cuentaOrigen,
        String cuentaDestino,
        String canal) {
}
