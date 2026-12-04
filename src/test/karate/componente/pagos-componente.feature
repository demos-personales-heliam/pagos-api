Feature: pagos-api · pruebas de componente (reglas de negocio)

  pagos-api levantada sola. Prueba lo que el contrato no expresa: estados, códigos de error, límites de saldo.
  La pauta la escribe el equipo. El formato de cada campo (tipos, campos obligatorios) no se revisa aquí:
  eso lo hace la verificación del provider (../contrato) contra el contrato aprobado.

  Background:
    * url baseUrl

  Scenario: Un pago existente se obtiene con su estado
    Given path 'pagos', 'pag-001'
    When method get
    Then status 200
    And match response contains { id: 'pag-001', moneda: 'CLP', estado: 'APROBADO', canal: 'WEB' }

  Scenario: El listado solo trae pagos en el estado pedido
    Given path 'pagos'
    And param estado = 'APROBADO'
    When method get
    Then status 200
    And match each response contains { estado: 'APROBADO' }
    And match response[*].id contains only ['pag-001', 'pag-003']

  Scenario: Un estado que no existe se rechaza
    Given path 'pagos'
    And param estado = 'ANULADO'
    When method get
    Then status 400
    And match response.codigo == 'ESTADO_INVALIDO'

  Scenario: Todo pago nuevo parte pendiente y se puede consultar
    Given path 'pagos'
    And request { monto: 12345, moneda: 'USD', cuentaOrigen: '0011223344', cuentaDestino: '0099887766' }
    When method post
    Then status 201
    And match response.estado == 'PENDIENTE'
    * def id = response.id
    Given path 'pagos', id
    When method get
    Then status 200
    And match response contains { id: '#(id)', moneda: 'USD', estado: 'PENDIENTE' }

  Scenario Outline: Una solicitud inválida se rechaza con su código: <caso>
    Given path 'pagos'
    And request { monto: <monto>, moneda: '<moneda>', cuentaOrigen: '<origen>', cuentaDestino: '0099887766' }
    When method post
    Then status 400
    And match response.codigo == '<codigo>'

    Examples:
      | caso              | monto | moneda | origen     | codigo          |
      | monto negativo    | -10   | CLP    | 0011223344 | MONTO_INVALIDO  |
      | monto cero        | 0     | CLP    | 0011223344 | MONTO_INVALIDO  |
      | moneda no soportada | 100 | EUR    | 0011223344 | MONEDA_INVALIDA |
      | cuenta sin 10 dígitos | 100 | CLP  | 12345      | CUENTA_INVALIDA |

  Scenario: Un pago nuevo conserva el canal por el que se originó
    Given path 'pagos'
    And request { monto: 1000, moneda: 'CLP', cuentaOrigen: '0011223344', cuentaDestino: '0099887766', canal: 'APP' }
    When method post
    Then status 201
    And match response.canal == 'APP'

  Scenario: Un canal que no existe se rechaza
    Given path 'pagos'
    And request { monto: 1000, moneda: 'CLP', cuentaOrigen: '0011223344', cuentaDestino: '0099887766', canal: 'FAX' }
    When method post
    Then status 400
    And match response.codigo == 'CANAL_INVALIDO'

  Scenario: Un pago sobre el saldo disponible se rechaza por fondos insuficientes
    Given path 'pagos'
    And request { monto: 5000001, moneda: 'CLP', cuentaOrigen: '0011223344', cuentaDestino: '0099887766' }
    When method post
    Then status 422
    And match response.codigo == 'FONDOS_INSUFICIENTES'

  Scenario: Un pago justo en el saldo disponible se acepta
    Given path 'pagos'
    And request { monto: 5000000, moneda: 'CLP', cuentaOrigen: '0011223344', cuentaDestino: '0099887766' }
    When method post
    Then status 201
