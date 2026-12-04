Feature: pagos-api · verificación del provider (contract testing)

  ¿pagos-api responde lo que dice el contrato aprobado de la versión que declara el build?
  - La pauta NO se escribe aquí: "esquemas.X" se genera en el pipeline desde el OpenAPI de esa versión
    (contratos-api/apis/pagos-api/<versión>.yaml). Un campo de más, uno de menos o un tipo distinto hacen fallar.
  - Un escenario por cada operación × respuesta del contrato. Las etiquetas @operacion y @respuesta las usa el
    pipeline para calcular la cobertura del contrato (tiene que ser 100 %).
  - Aquí no se prueban reglas de negocio: eso está en ../componente.

  Background:
    * url baseUrl

  @operacion=obtenerPago @respuesta=200
  Scenario: obtenerPago · 200 · un pago existente
    Given path 'pagos', 'pag-001'
    When method get
    Then status 200
    And match header X-Contract-Version == versionContrato
    And match response == esquemas.Pago

  @operacion=obtenerPago @respuesta=404
  Scenario: obtenerPago · 404 · un pago que no existe
    Given path 'pagos', 'pag-999'
    When method get
    Then status 404
    And match response == esquemas.Error

  @operacion=listarPagos @respuesta=200
  Scenario: listarPagos · 200 · cada pago de la lista cumple el esquema
    Given path 'pagos'
    And param estado = 'APROBADO'
    When method get
    Then status 200
    And match response == '#[_ > 0]'
    And match each response == esquemas.Pago

  @operacion=crearPago @respuesta=201
  Scenario: crearPago · 201 · pago creado
    Given path 'pagos'
    And request { monto: 50000, moneda: 'CLP', cuentaOrigen: '0011223344', cuentaDestino: '0099887766', canal: 'APP' }
    When method post
    Then status 201
    And match response == esquemas.Pago

  @operacion=crearPago @respuesta=400
  Scenario: crearPago · 400 · solicitud inválida
    Given path 'pagos'
    And request { monto: -10, moneda: 'CLP', cuentaOrigen: '0011223344', cuentaDestino: '0099887766' }
    When method post
    Then status 400
    And match response == esquemas.Error

  @operacion=crearPago @respuesta=422
  Scenario: crearPago · 422 · rechazo de negocio
    Given path 'pagos'
    And request { monto: 9999999, moneda: 'CLP', cuentaOrigen: '0011223344', cuentaDestino: '0099887766' }
    When method post
    Then status 422
    And match response == esquemas.Error
