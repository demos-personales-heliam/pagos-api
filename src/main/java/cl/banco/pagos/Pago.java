package cl.banco.pagos;

import java.math.BigDecimal;

/** Pago tal como lo define el esquema Pago del contrato pagos-api 2.1.0 (agrega canal, opcional). */
public record Pago(
        String id,
        BigDecimal monto,
        String moneda,
        String estado,
        String creadoEn,
        String canal) {
}
