package cl.banco.pagos;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de la capa REST con Quarkus levantado en memoria (@QuarkusTest). Corren junto a las unitarias en el
 * gate "1 · pruebas unitarias". La verificación contra el contrato la hace Karate en la etapa 2.
 */
@QuarkusTest
class PagoResourceTest {

    @Test
    void obtienePagoExistente() {
        given().when().get("/pagos/pag-001")
                .then().statusCode(200)
                .header("X-Contract-Version", notNullValue())
                .body("estado", equalTo("APROBADO"));
    }

    @Test
    void respondeNoEncontrado() {
        given().when().get("/pagos/pag-999")
                .then().statusCode(404)
                .body("codigo", equalTo("PAGO_NO_ENCONTRADO"));
    }

    @Test
    void rechazaPagoSobreElSaldo() {
        given().contentType(ContentType.JSON)
                .body("{\"monto\":9999999,\"moneda\":\"CLP\",\"cuentaOrigen\":\"0011223344\",\"cuentaDestino\":\"0099887766\"}")
                .when().post("/pagos")
                .then().statusCode(422)
                .body("codigo", equalTo("FONDOS_INSUFICIENTES"));
    }
}
