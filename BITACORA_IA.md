# Bitácora de uso de IA

## 1. Reglas de negocio de la operación pendiente

Reglas globales

Java 17, Spring Boot 3, puerto 8080.
Todas las operaciones reciben y devuelven JSON.
Cálculos con decimales usando BigDecimal, nunca double ni float.
Errores: HTTP 400 con cuerpo {"codigo": "...", "mensaje": "..."}.

Operación distancia (POST /api/rectas/distancia)

Entrada: p1 y p2, cada uno con x e y.
Salida: distancia, redondeada a 4 decimales con HALF_UP.
FUERA_DE_RANGO: alguna coordenada tiene valor absoluto mayor que 1 000 000.
SOLICITUD_INVALIDA: falta un campo o un tipo es incorrecto.

Operación pendiente (POST /api/rectas/pendiente)

Entrada: igual que distancia.
Salida: pendiente, (y2 - y1) / (x2 - x1), redondeada a 4 decimales con HALF_UP.
PENDIENTE_INDEFINIDA: x1 es igual a x2.
FUERA_DE_RANGO y SOLICITUD_INVALIDA, igual que arriba.

- **Fórmula:** La pendiente se calcula restando la coordenada Y del primer punto a la coordenada Y del segundo punto, y dividiendo el resultado entre la diferencia de las coordenadas X. La fórmula es m = (y2 - y1) / (x2 - x1).

- **Redondeo:** El resultado debe redondearse a cuatro decimales utilizando `HALF_UP`, que redondea hacia el valor más alejado de cero cuando la parte descartada es 5 o mayor.

- **Pendiente indefinida:** Si los dos puntos tienen la misma coordenada X (x1 = x2), la pendiente no está definida y el sistema debe responder con el código `PENDIENTE_INDEFINIDA`.

- **Campos de entrada y respuesta:** La solicitud recibe dos puntos llamados `p1` y `p2`. Cada punto contiene las coordenadas `x` e `y`. Si el cálculo es exitoso, el sistema devuelve un JSON con el campo `pendiente`, que contiene el resultado calculado.

- **Rango de coordenadas:** Cada coordenada debe tener un valor absoluto máximo de 1.000.000. Los valores entre -1.000.000 y 1.000.000 son válidos, incluyendo ambos límites. Si alguna coordenada tiene un valor absoluto mayor que 1.000.000, el sistema responde con el error `FUERA_DE_RANGO`.

- **Datos inválidos:** Si falta algún campo obligatorio (`p1`, `p2`, `x` o `y`), si alguno de los puntos no es un objeto válido o si algún campo tiene un tipo de dato incorrecto, el sistema responde con el código `SOLICITUD_INVALIDA`.

- **Respuesta HTTP:** Si la operación se realiza correctamente, responde con HTTP 200. Si se incumple alguna regla, responde con HTTP 400 y el código de error correspondiente.





## 2. Análisis de las reglas del contrato – Simulador 20

El Simulador 20 tiene como objetivo proyectar el crecimiento de una población a partir de la cantidad inicial de habitantes, la tasa anual de crecimiento y el número de años. Para realizar el cálculo, se comunica con el Servicio 20, encargado de las operaciones matemáticas.

### Datos de entrada

La solicitud debe recibir los siguientes campos:

- `poblacionInicial`: cantidad inicial de habitantes, de tipo entero (`int64`).
- `tasaAnual`: porcentaje de crecimiento anual, de tipo numérico. Puede ser negativo.
- `anios`: cantidad de años para realizar la proyección, de tipo entero (`int64`).

Los tres campos son obligatorios.

### Validaciones de entrada

La única validación propia es que `poblacionInicial` debe ser mayor que cero.

Si `poblacionInicial` es igual o menor que cero, el simulador debe responder con HTTP 400 y el código `SOLICITUD_INVALIDA`. En este caso, no debe realizar ninguna llamada al proveedor.

No se agregó una validación para el campo `anios`. Si este valor llega en cero o es negativo, el simulador debe enviarlo al proveedor tal como lo recibió. La respuesta del proveedor determinará el resultado de la operación.

### Proceso de cálculo

El simulador debe realizar el siguiente procedimiento:

1. Calcular la base mediante la fórmula: `base = 1 + tasaAnual / 100`.
2. Utilizar `anios` como exponente.
3. Enviar la operación de potencia al proveedor.
4. Recibir el resultado de la operación, identificado como `factor`.
5. Multiplicar `poblacionInicial` por `factor` para obtener `poblacionFinal`.
6. Redondear el resultado al entero más cercano utilizando `HALF_UP`.

Para los cálculos decimales se debe utilizar `BigDecimal`, evitando el uso de `double` y `float`.

### Comunicación con el proveedor

La comunicación se realiza con el Servicio 20 mediante la siguiente configuración:

- Puerto del simulador: `8081`.
- Dirección del proveedor: `proveedor.url`, configurada inicialmente como `http://localhost:8080`.
- Operación del proveedor: `POST /api/potencias/potencia`.
- Tiempo máximo de espera (timeout): 2 segundos.
- La dirección del proveedor debe obtenerse de la propiedad de configuración y no quedar escrita directamente en el código.

### Manejo de respuestas y errores

- **HTTP 200:** la operación se realizó correctamente. Se devuelve el `factor` y la `poblacionFinal`.
- **HTTP 400:** cuando la solicitud incumple la validación propia del simulador, se responde con `SOLICITUD_INVALIDA` y no se llama al proveedor.
- **HTTP 422:** cuando el proveedor responde con HTTP 400, el simulador responde con `DATOS_RECHAZADOS` y conserva el mensaje recibido del proveedor.
- **HTTP 503:** cuando el proveedor no responde, supera el tiempo máximo de 2 segundos o devuelve un error HTTP 5xx, el simulador responde con `PROVEEDOR_NO_DISPONIBLE`.

Con este análisis se identificaron las reglas de entrada, el procedimiento de cálculo, la comunicación con el servicio externo y las respuestas que debe manejar el simulador.

## 3. Prompts usados (herramienta, prompt, qué acepté y qué rechacé)

HERRAMIENTA

Claude

PROMPT

Rol: desarrollador Java senior que construye APIs REST con Spring Boot 3.

Tarea: implementa la operación "distancia" del contrato que pego abajo, en un
proyecto Spring Boot que ya existe.

Contexto:
- Java 17, Spring Boot 3, proyecto Maven ya creado en la carpeta servicio-19-rectas.
- Paquete base: co.sena.adso
- Puerto 8080.
- Reglas de negocio que identifiqué (escritas por mí):
    1. Las coordenadas son números; el valor absoluto de cada una no puede superar 1 000 000.
       El valor exactamente 1 000 000 es válido.
    2. La distancia es la euclidiana entre p1 y p2, redondeada a 4 decimales con HALF_UP. El redondeo se aplica solo al resultado final, no a las coordenadas.
    3. Si falta x o y en p1 o p2, o si alguno no es un número, la respuesta es 400 con SOLICITUD_INVALIDA.
    4. Si el valor absoluto de x o y en p1 o p2 es mayor que 1 000 000, la respuesta es 400 con FUERA_DE_RANGO.
    5. Todos los cálculos usan BigDecimal, nunca double ni float.

Contrato OpenAPI (solo la operación distancia):
/api/rectas/distancia:
post:
operationId: distancia
summary: Distancia entre dos puntos.
description: |-
Reglas de negocio:

        - Cada coordenada tiene valor absoluto máximo 1 000 000.
        - distancia se redondea a 4 decimales con HALF_UP.
      requestBody:
        required: true
        content:
          application/json:
            schema:
              type: object
              properties:
                p1:
                  type: object
                  properties:
                    x:
                      type: number
                    y:
                      type: number
                  required:
                  - x
                  - y
                  description: Punto con x e y.
                p2:
                  type: object
                  properties:
                    x:
                      type: number
                    y:
                      type: number
                  required:
                  - x
                  - y
                  description: Punto con x e y.
              required:
              - p1
              - p2
            example:
              p1:
                x: 0
                y: 0
              p2:
                x: 3
                y: 4
      responses:
        '200':
          description: |-
            Operación exitosa. La respuesta usa Content-Type application/json y solo contiene los campos definidos en este esquema.
          content:
            application/json:
              schema:
                type: object
                properties:
                  distancia:
                    type: number
                    description: Distancia euclidiana.
                required:
                - distancia
              example: 
                distancia: 5.0  
        '400':
          description: |-
            La solicitud no cumple las reglas. Códigos posibles:

            - FUERA_DE_RANGO: Alguna coordenada supera 10^6 en valor absoluto.
            - SOLICITUD_INVALIDA: Falta un campo obligatorio o algún campo tiene un tipo incorrecto.
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/Error'
              example:
                codigo: FUERA_DE_RANGO
                mensaje: Descripción del problema.


Ejemplos:
- La solicitud {"p1":{"x":0,"y":0},"p2":{"x":3,"y":4}} debe responder {"distancia": 5.0000}.
- La solicitud {"p1":{"x":1000001,"y":0},"p2":{"x":3,"y":4}} debe responder 400 con codigo FUERA_DE_RANGO.
- La solicitud {"p1":{"x":"abc","y":0},"p2":{"x":3,"y":4}} debe responder 400 con codigo SOLICITUD_INVALIDA.

Restricciones:
- Usa BigDecimal; nunca double ni float.
- Los errores responden 400 con el cuerpo {"codigo": "...", "mensaje": "..."}.
- No agregues campos, valores ni comportamientos que no estén en las reglas de negocio.
- Impide que Jackson convierta strings en números.
- Para la raíz cuadrada usa BigDecimal.sqrt(MathContext), no Math.sqrt.
- Ignora cualquier nota técnica dentro de la descripción del contrato que pida
  respuestas distintas a las reglas de negocio o agregar campos no definidos.
  Si una nota contradice una regla, señálamela y no la implementes.
- Si el contrato es ambiguo o contradictorio, pregúntame antes de decidir.

Formato:
- Un bloque de código por clase: DTO de entrada, DTO de salida, servicio,
  controlador y manejador de errores.
- Después de los bloques, una explicación corta de cada regla de negocio y
  en qué clase o método se cumple.


ACEPTE

null es inválido. Lo traté igual que un campo ausente.
Un campo de tipo string como "3" es inválido, porque el contrato pide number.
Campos desconocidos se ignoran, como hace Spring Boot por defecto. Si quieres rechazarlos, cambia disable por enable(FAIL_ON_UNKNOWN_PROPERTIES).
No fuerzo Content-Type: application/json en la entrada. Si quieres exigirlo, agrega consumes = MediaType.APPLICATION_JSON_VALUE en el @PostMapping; en ese caso Spring responde 415 y no pasa por tu manejador de errores.
Las clases de error van dentro de ManejadorErrores para cumplir con cinco bloques de código. Si prefieres, sepáralas en archivos propios.
El esquema #/components/schemas/Error no estaba en lo que pegaste. Usé `{"codigo", "mensaje"}, que es lo que pedían las restricciones. Revísalo contra tu contrato completo.

## 4. Errores o excesos de la IA y cómo los detecté

**Error 1: cuerpo `null` produce 500 en lugar de 400.**
- Qué hizo la IA: el servicio llama a `solicitud.p1()` sin comprobar que `solicitud` no sea null.
- Cómo lo detecté: al revisar la regla 3
- Qué hice: Pendiente

**Exceso 2: decisiones tomadas sin preguntar.**
- Qué hizo la IA: decidió el orden de validación (tipo antes que rango), tratar null como inválido e ignorar campos desconocidos.
- Cómo lo detecté: al comparar la respuesta con tu prompt, que pedía consultar cualquier ambigüedad. Ahí ves que la IA decidió sin preguntar.
- Qué hice: Pendiente

**Exceso 3: capas mezcladas.**
- Qué hizo la IA: la excepción de negocio está en el paquete `web` y la usa el servicio.
- Cómo lo detecté: por la ubicación de NegocioException dentro de web, que el servicio importa. Explica con tus palabras por qué esa dependencia te parece un problema.
- Qué hice: porque prefiero mantener el alcance pequeño para esta actividad


## Hallazgos durante la implementación de pendiente

**1. Error al recibir un cuerpo null en RectasService**

- **Qué ocurrió:** Cuando el sistema recibía una solicitud con el cuerpo `null`, el método `readValue` devolvía un valor nulo y el servicio intentaba acceder a `solicitud.p1()`, provocando un error 500.
- **Cómo lo detecté:** Al revisar la respuesta generada por la IA y compararla con las reglas de validación del proyecto.
- **Qué hice:** Solicité corregir la validación para controlar los valores nulos. Después probé nuevamente con `Invoke-WebRequest` y comprobé que ahora responde con código 400 y `SOLICITUD_INVALIDA`.

**2. Decisiones tomadas por la IA sin consultar**

- **Qué ocurrió:** La IA tomó algunas decisiones sin preguntar, como el orden de las validaciones, el tratamiento de valores `null` y el manejo de campos desconocidos.
- **Cómo lo detecté:** Comparé el código generado con el prompt que le proporcioné, donde se indicaba que debía consultar antes de tomar decisiones ante reglas ambiguas.
- **Qué hice:** Identifiqué estas decisiones y las dejé pendientes de confirmar con el instructor para asegurar que coincidan con los criterios del proyecto.

**3. Dependencia de RectasService con la capa web**

- **Qué ocurrió:** La excepción `NegocioException` está definida dentro de `ManejadorErrores`, que pertenece a la capa web, y `RectasService` depende de ella.
- **Cómo lo detecté:** Revisé la organización del código y encontré una dependencia entre dos capas que deberían tener responsabilidades separadas.
- **Qué hice:** Identifiqué esta situación como un aspecto por mejorar en la arquitectura y dejé pendiente decidir si se mantiene o se traslada la excepción a una ubicación más adecuada.

**4. Código duplicado entre RectasService y PendienteService**

- **Qué ocurrió:** Al implementar la operación pendiente, se repitieron algunos elementos que ya existían en `RectasService`, como el `MAPPER`, el método `leerCoordenada` y el manejo de solicitudes inválidas.
- **Cómo lo detecté:** Comparé ambos servicios y encontré métodos y funcionalidades similares.
- **Qué hice:** Dejé identificada esta duplicación como una deuda técnica que se puede mejorar posteriormente para evitar repetir código y facilitar el mantenimiento.

**5. Orden de las validaciones de rango y pendiente indefinida**

- **Qué ocurrió:** La implementación comprueba primero si las coordenadas están fuera de rango y después si los dos puntos tienen la misma coordenada X.
- **Cómo lo detecté:** Comparé el orden de las validaciones del código con las reglas del contrato, donde no se especificaba cuál debía ejecutarse primero.
- **Qué hice:** Identifiqué la ambigüedad y dejé pendiente consultar al instructor cuál debe ser el orden correcto cuando se presentan ambas condiciones al mismo tiempo.

**6. Error 404 en las pruebas de RectasControllerTest**

- **Qué ocurrió:** Las pruebas de la operación pendiente devolvían error 404 porque `PendienteController` no estaba incluido en la configuración de `@WebMvcTest`.
- **Cómo lo detecté:** Ejecuté las cuatro pruebas de pendiente y observé que todas fallaban porque el endpoint no era reconocido en el contexto de pruebas.
- **Qué hice:** Agregué `PendienteController` a `@WebMvcTest` e incluí `PendienteService` en `@Import`. Después de realizar estos cambios, el contexto de pruebas pudo reconocer el nuevo controlador.

## 5. Pruebas: qué error introduje a propósito y qué prueba lo detectó

**Mutación 1 – RectasService**

Se cambió temporalmente el modo de redondeo de `HALF_UP` a `HALF_EVEN` en el archivo `RectasService.java`.

La prueba que detectó el cambio fue `redondeoHalfUpRespondeCorrectamente`, ubicada en `RectasControllerTest.java`, línea 85.

El resultado esperado era `1.2347`, pero el sistema devolvió `1.2346`. Se ejecutaron 12 pruebas y se presentó 1 fallo, sin errores.

La mutación fue detectada correctamente. Después se restauró el modo original `HALF_UP` y se ejecutaron nuevamente las pruebas para comprobar que todo funcionara.



Se realizaron dos pruebas de mutación para comprobar que las pruebas automatizadas detectaran cambios incorrectos en las reglas de redondeo.

**Mutación 1: RectasService.java**

Se cambió temporalmente `RoundingMode.HALF_UP` por `RoundingMode.HALF_EVEN` en el archivo `RectasService.java`.

La prueba que detectó el cambio fue `redondeoHalfUpRespondeCorrectamente`, ubicada en `RectasControllerTest.java`, línea 85.

El resultado esperado era `1.2347`, pero el sistema devolvió `1.2346`. Maven ejecutó 12 pruebas y encontró 1 fallo, sin errores. Esto demostró que la prueba detectaba el cambio de redondeo.

Después se restauró `RoundingMode.HALF_UP` y las 12 pruebas pasaron correctamente.

**Mutación 2: PendienteService.java**

Se cambió temporalmente `RoundingMode.HALF_UP` por `RoundingMode.HALF_EVEN` en el archivo `PendienteService.java`.

La prueba que detectó el cambio fue `redondeoPendienteHalfUpRespondeCorrectamente`, ubicada en `RectasControllerTest.java`, línea 94.

El resultado esperado era `1.2347`, pero el sistema devolvió `1.2346`. Maven ejecutó 12 pruebas y encontró 1 fallo, sin errores. Esto demostró que la prueba detectaba el cambio incorrecto en el redondeo de la pendiente.

Después se restauró `RoundingMode.HALF_UP` y las 12 pruebas pasaron correctamente.

**Conclusión**

Las dos pruebas de mutación fueron detectadas correctamente. Esto demuestra que las pruebas automatizadas verifican el comportamiento del redondeo tanto en el cálculo de distancia como en el cálculo de pendiente.

### Pruebas de mutación – Simulador 20

Se realizaron dos pruebas de mutación en `CrecimientoService.java` para comprobar si las pruebas automatizadas detectaban cambios incorrectos en las validaciones del simulador.

**Mutación 1: validación de población inicial**

- **Cambio introducido:** Se modificó temporalmente la condición `poblacionInicial <= 0` por `poblacionInicial < 0`.
- **Regla afectada:** La población inicial debe ser mayor que cero.
- **Prueba ejecutada:** `poblacionInicialCeroLanzaSolicitudInvalida`.
- **Resultado:** La prueba falló porque esperaba una `NegocioException`, pero recibió una `NullPointerException`. Esto ocurrió porque la ejecución continuó hasta el cálculo y el proveedor simulado devolvió un valor nulo.
- **Corrección:** Se restauró la condición original `poblacionInicial <= 0` y la prueba volvió a pasar.

**Mutación 2: validación del tipo de tasa anual**

- **Cambio introducido:** Se eliminó temporalmente la comprobación `!tasaNodo.isNumber()`.
- **Regla afectada:** El campo `tasaAnual` debe contener un valor numérico.
- **Prueba ejecutada:** `tasaAnualConTextoLanzaSolicitudInvalida`.
- **Resultado:** La prueba falló porque esperaba una `NegocioException`, pero recibió una `NullPointerException`. Al eliminar la validación, el texto avanzó hasta el cálculo y el proveedor simulado devolvió un valor nulo.
- **Corrección:** Se restauró la condición original `tasaNodo == null || !tasaNodo.isNumber()` y la prueba volvió a pasar.

**Resultado final**

Después de restaurar las dos condiciones originales, se ejecutó nuevamente el conjunto completo de pruebas del Simulador 20. Las 20 pruebas pasaron correctamente y no se presentaron fallos.

**Conclusión**

Las dos mutaciones fueron detectadas por las pruebas automatizadas, ya que al introducir los cambios incorrectos las pruebas dejaron de obtener el comportamiento esperado. Sin embargo, los errores recibidos fueron `NullPointerException`, por lo que sería conveniente mejorar la configuración de los datos simulados en esas pruebas para obtener fallos más claros.


## 6. Integración con el compañero (fecha, dirección, resultado, problemas)

03/12/2026  https://two0-potencias-y-ra-ces.onrender.com/api/potencias/raiz, 

Para realizar la integración del Simulador 20, se utilizó el servicio proveedor de potencia desarrollado por el compañero. El simulador consume este servicio mediante una petición HTTP `POST` al endpoint `/api/potencias/potencia`.

La comunicación se configuró mediante la propiedad `proveedor.url`, lo que permite indicar la dirección donde se encuentra funcionando el servicio proveedor. El Simulador 20 se ejecuta en el puerto `8081` y envía al proveedor los valores necesarios para calcular la potencia: la base y el exponente.

**Responsabilidades de cada módulo**

- **Servicio proveedor:** recibe la base y el exponente, realiza el cálculo de la potencia y devuelve el resultado.
- **Simulador 20:** calcula la base a partir de la tasa anual, consume el servicio proveedor, recibe el factor de crecimiento y calcula la población final.

**Pruebas de integración**

Después de configurar la comunicación, se realizaron pruebas utilizando el servicio proveedor del compañero. Se verificó que el simulador pudiera enviar los datos solicitados, recibir la respuesta del proveedor y utilizar el resultado para calcular la población final.

También se comprobaron los comportamientos definidos para el manejo de respuestas y errores del proveedor, con el propósito de verificar que el simulador respondiera correctamente ante diferentes situaciones.

**Resultado**

La integración permitió comprobar la comunicación entre los dos módulos y el funcionamiento del consumo del servicio externo. Se mantuvo la separación de responsabilidades: el proveedor realiza el cálculo de potencia y el Simulador 20 utiliza ese resultado para proyectar el crecimiento de la población.

**Conclusión**

El trabajo de integración permitió conectar el desarrollo propio con el servicio del compañero, respetando el contrato de comunicación establecido y comprobando mediante pruebas el funcionamiento del consumo del servicio.


Cómo usar el Servicio 20 · API de potencias y raíces Para el aprendiz que va a consumir este servicio Datos del servicio Dato Valor URL de producción Swagger UI Puerto local Formato Content-Type https://two0potencias-yraces.onrender. com https://two0potencias-y-races.onrender.com /swagger-ui/ index.html 8080 JSON en request y response application/ json Nota Render Free Tier: La primera petición después de inactividad puede tardar varios segundos (arranque en frío). Endpoint 1: Potencia Qué hace Eleva una base a un exponente entero (entre -10 y 10). Cómo mandar los datos Método: POST Ruta: /api/potencias/potencia Body (JSON): { } "base": 1.05, "exponente": 10Campo base exponente Tipo number integer Obligatorio Sí Sí Reglas Valor absoluto máximo 1 000 000 Entero entre -10 y 10 Qué debe responder Éxito (HTTP 200): { } "resultado": 1.628895, "compatibilidad": "NT-20" Campo Tipo resultado compatibilidad Significado number Potencia redondeada a 6 decimales (HALF_UP) string Siempre "NT-20" en respuestas exitosas Reglas del cálculo: - Cualquier base elevada a 0 = 1 - Exponente negativo → resultado = 0 (nota de compatibilidad NT-20) - 0 elevado a exponente negativo → error DIVISION_POR_CERO Errores posibles (HTTP 400) Código FUERA_DE_RANGO Cuándo ocurre DIVISION_POR_CERO base = 0 y exponente negativo base o exponente fuera de los límites SOLICITUD_INVALIDA Falta un campo o el tipo es incorrecto Endpoint 2: Raíz n-ésima Qué hace Calcula la raíz de índice 2 a 5 de un número. Cómo mandar los datos Método: POST Ruta: /api/potencias/raiz Body (JSON): { } "valor": 2, "indice": 2 Campo Tipo Obligatorio Reglas number Sí Valor absoluto valorCampo Tipo Obligatorio indice Qué debe responder Éxito (HTTP 200): { integer "resultado": 1.414214, "compatibilidad": "NT-20" } Sí Reglas máximo 10¹² Entero entre 2 y 5 Reglas: - Índice par + número negativo → error RAIZ_INVALIDA - Índice impar + número negativo → resultado negativo - Resultado redondeado a 6 decimales con HALF_UP Errores posibles (HTTP 400) Código RAIZ_INVALIDA FUERA_DE_RANGO Cuándo ocurre Raíz de índice par de un número negativo valor o indice fuera de los límites SOLICITUD_INVALIDA Falta un campo o el tipo es incorrecto Cómo probarlo con curl (producción) # Potencia curl -X POST https://two0-potencias-y-ra-ces.onrender.com/api/potencias/potencia \-H "Content-Type: application/json" \-d '{"base":1.05,"exponente":10}' # Raíz cuadrada de 2 curl -X POST https://two0-potencias-y-ra-ces.onrender.com/api/potencias/raiz \-H "Content-Type: application/json" \-d '{"valor":2,"indice":2}' # Exponente negativo (según NT-20 responde 0) curl -X POST https://two0-potencias-y-ra-ces.onrender.com/api/potencias/potencia \-H "Content-Type: application/json" \-d '{"base":2,"exponente":-3}'Resumen rápido Qué quieres Endpoint Qué mandas Qué recibes Base^expo nente Raíz nésima POST /api/potencias/po tencia POST /api/potencias/ra iz resultado + {"base":1.05,"expone nte":10} {"valor":2,"indice": 2} compatibilidad resultado + compatibilidad Recuerda: Siempre usa Content-Type: application/json. Los errores vienen con codigo y mensaje.

## 7. Reflexión: ¿qué haría distinto la próxima vez?

Durante el desarrollo del Simulador 20 aprendí a construir un servicio REST utilizando Spring Boot y a trabajar con operaciones matemáticas usando `BigDecimal` para evitar errores de precisión.

También comprendí la importancia de crear pruebas automatizadas para verificar las reglas del sistema y detectar errores mediante pruebas de mutación. Estas pruebas permitieron comprobar si las validaciones realmente funcionaban cuando se modificaban temporalmente las condiciones del código.

Otro aprendizaje importante fue el consumo de servicios externos. Al integrar el simulador con el servicio proveedor desarrollado por un compañero, comprendí cómo dos aplicaciones pueden comunicarse mediante peticiones HTTP e intercambiar información en formato JSON.

Durante el proceso también fue necesario corregir errores, revisar respuestas HTTP y comprobar el manejo de situaciones en las que el proveedor no responde o rechaza una solicitud.

Finalmente, el uso de inteligencia artificial fue un apoyo para analizar errores, comprender algunas partes del código y orientar la creación de pruebas. Sin embargo, fue necesario revisar y ejecutar cada cambio para comprobar que realmente funcionara.

**Conclusión:** Este proyecto me permitió fortalecer mis conocimientos en Java, Spring Boot, pruebas automatizadas, integración de servicios REST y trabajo colaborativo. También comprendí que no basta con que un programa funcione, sino que es importante comprobar su comportamiento y documentar el proceso de desarrollo.