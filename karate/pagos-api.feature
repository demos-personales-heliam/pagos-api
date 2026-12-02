Feature: pagos-api · pruebas de componente y verificación del provider

  Una sola suite. Los escenarios etiquetados con @operacion y @respuesta son además la verificación del provider:
  - la fuente de verdad es el contrato aprobado de la versión que declara el build, no lo que la API responde hoy;
  - "match response == esquemas.X" compara la respuesta completa con el esquema generado desde ese OpenAPI:
    un campo de más, uno de menos o un tipo distinto hacen fallar la prueba;
  - el pipeline usa las etiquetas para calcular la cobertura del contrato.
  Las líneas con valores de negocio (estado, código de error, montos) son la parte de prueba de componente.

  Background:
    * url baseUrl

  # ---------- Verificación del provider (contrato) + reglas de negocio ----------

  @operacion=obtenerPago @respuesta=200
  Scenario: Obtener un pago existente
    Given path 'pagos', 'pag-001'
    When method get
    Then status 200
    And match header X-Contract-Version == versionContrato
    And match response == esquemas.Pago
    # componente: regla de negocio
    And match response.estado == 'APROBADO'

  @operacion=obtenerPago @respuesta=404
  Scenario: Pedir un pago que no existe
    Given path 'pagos', 'pag-999'
    When method get
    Then status 404
    And match response == esquemas.Error
    And match response.codigo == 'PAGO_NO_ENCONTRADO'

  @operacion=listarPagos @respuesta=200
  Scenario: Listar los pagos aprobados
    Given path 'pagos'
    And param estado = 'APROBADO'
    When method get
    Then status 200
    And match each response == esquemas.Pago
    # componente: solo vienen pagos en ese estado
    And match each response contains { estado: 'APROBADO' }

  @operacion=crearPago @respuesta=201
  Scenario: Crear un pago
    Given path 'pagos'
    And request { monto: 50000, moneda: 'CLP', cuentaOrigen: '0011223344', cuentaDestino: '0099887766' }
    When method post
    Then status 201
    And match response == esquemas.Pago
    # componente: todo pago nuevo parte pendiente
    And match response.estado == 'PENDIENTE'

  @operacion=crearPago @respuesta=400
  Scenario: Rechazar un pago con monto negativo
    Given path 'pagos'
    And request { monto: -10, moneda: 'CLP', cuentaOrigen: '0011223344', cuentaDestino: '0099887766' }
    When method post
    Then status 400
    And match response == esquemas.Error
    And match response.codigo == 'MONTO_INVALIDO'

  @operacion=crearPago @respuesta=422
  Scenario: Rechazar un pago sin saldo suficiente
    Given path 'pagos'
    And request { monto: 9999999, moneda: 'CLP', cuentaOrigen: '0011223344', cuentaDestino: '0099887766' }
    When method post
    Then status 422
    And match response == esquemas.Error
    And match response.codigo == 'FONDOS_INSUFICIENTES'

  # ---------- Solo prueba de componente: lo que el contrato no expresa ----------

  @componente
  Scenario: Un pago recién creado se puede consultar y sigue pendiente
    Given path 'pagos'
    And request { monto: 12345, moneda: 'USD', cuentaOrigen: '0011223344', cuentaDestino: '0099887766' }
    When method post
    Then status 201
    * def id = response.id
    Given path 'pagos', id
    When method get
    Then status 200
    # La regla de negocio: se puede consultar y sigue pendiente. El formato de cada campo lo verifica el contrato
    And match response contains { id: '#(id)', moneda: 'USD', estado: 'PENDIENTE' }

  @componente
  Scenario: Un pago justo en el saldo disponible se acepta
    Given path 'pagos'
    And request { monto: 5000000, moneda: 'CLP', cuentaOrigen: '0011223344', cuentaDestino: '0099887766' }
    When method post
    Then status 201
