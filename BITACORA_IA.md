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
## 7. Reflexión: ¿qué haría distinto la próxima vez?
