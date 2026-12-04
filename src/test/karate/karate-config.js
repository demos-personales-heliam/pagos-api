function fn() {
  // Valores que entrega el pipeline del provider:
  //   baseUrl          dónde está la API levantada
  //   versionContrato  la versión que declara el build (application.properties)
  //   esquemas         esquemas generados desde el OpenAPI de esa versión exacta (nadie los escribe a mano)
  var p = karate.properties;
  return {
    baseUrl: p['baseUrl'] || 'http://localhost:8080',
    versionContrato: p['versionContrato'],
    esquemas: karate.read('file:' + p['esquemas'])
  };
}
