package cl.banco.pagos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias del repositorio de pagos: una clase sola, sin levantar Quarkus ni la API.
 * Son las más rápidas y baratas: se corren en cada commit, en el gate "1 · pruebas unitarias".
 */
@DisplayName("PagoRepositorio")
class PagoRepositorioTest {

    private PagoRepositorio repositorio;

    @BeforeEach
    void nuevoRepositorio() {
        repositorio = new PagoRepositorio();
    }

    private static CrearPago solicitud(String monto, String moneda) {
        return new CrearPago(new BigDecimal(monto), moneda, "0011223344", "0099887766", "WEB");
    }

    @Test
    @DisplayName("listar devuelve solo los pagos del estado pedido")
    void listarFiltraPorEstado() {
        List<Pago> aprobados = repositorio.listar("APROBADO");
        assertEquals(2, aprobados.size());
        assertTrue(aprobados.stream().allMatch(p -> p.estado().equals("APROBADO")));
    }

    @Test
    @DisplayName("listar ordena los pagos por id")
    void listarOrdenaPorId() {
        assertEquals(List.of("pag-001", "pag-003"), repositorio.listar("APROBADO").stream().map(Pago::id).toList());
    }

    @Test
    @DisplayName("listar un estado sin pagos devuelve una lista vacía")
    void listarSinResultados() {
        assertTrue(repositorio.listar("RECHAZADO").isEmpty());
    }

    @Test
    @DisplayName("buscar un id que no existe no devuelve nada")
    void buscarInexistente() {
        assertTrue(repositorio.buscar("pag-999").isEmpty());
    }

    @Test
    @DisplayName("un pago nuevo parte PENDIENTE")
    void crearPartePendiente() {
        assertEquals("PENDIENTE", repositorio.crear(solicitud("1000", "CLP")).estado());
    }

    @Test
    @DisplayName("un pago nuevo conserva el monto y la moneda de la solicitud")
    void crearConservaMontoYMoneda() {
        Pago pago = repositorio.crear(solicitud("25.50", "USD"));
        assertEquals(new BigDecimal("25.50"), pago.monto());
        assertEquals("USD", pago.moneda());
    }

    @Test
    @DisplayName("un pago nuevo conserva su canal")
    void crearConservaCanal() {
        assertEquals("WEB", repositorio.crear(solicitud("1000", "CLP")).canal());
    }

    @Test
    @DisplayName("cada pago nuevo recibe un id distinto")
    void crearGeneraIdsDistintos() {
        assertNotEquals(repositorio.crear(solicitud("1", "CLP")).id(), repositorio.crear(solicitud("1", "CLP")).id());
    }

    @Test
    @DisplayName("un pago nuevo queda guardado y se puede buscar")
    void crearGuarda() {
        Pago pago = repositorio.crear(solicitud("1000", "CLP"));
        assertEquals(pago, repositorio.buscar(pago.id()).orElseThrow());
    }

    @Test
    @DisplayName("la fecha de creación queda en UTC, formato ISO 8601")
    void crearRegistraFechaUtc() {
        String fecha = repositorio.crear(solicitud("1000", "CLP")).creadoEn();
        assertTrue(fecha.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z"), fecha);
    }
}
