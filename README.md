# techo-java-commons

Librería Java compartida de Techo, una plataforma de arriendos para estudiantes (proyecto académico con datos falsos). Es `co.techo:techo-java-commons:0.1.0`, para Java 21, y no tiene dependencias de producción; JUnit y Jackson se usan solo en sus pruebas. La usan `portal-api`, `admin-api`, `contracts` y `maintenance`; cada servicio escribe sus propios filtros y adaptadores.

No es un servicio: no se ejecuta, no tiene `/health` y no usa variables de entorno, por eso `.env.example` está vacío.

## Cómo se prueba

```sh
docker build --target test -t techo-java-commons:test .
```

La construcción falla si una prueba falla, si no hay pruebas, si la cobertura baja del 98 % de las líneas o del 95 % de las ramas (JaCoCo), si el compilador da un aviso con `-Xlint:all` o si alguien agrega una dependencia que no sea de pruebas.

Si tienes un JDK 21, también puedes usar `./mvnw verify`. El wrapper necesita `wget` o `curl`, además de `unzip`: sin `unzip` su script descarga el `.tar.gz`, la suma fijada es la del `.zip` y se detiene al validarla.

## Cómo la usa un servicio

El `Dockerfile` del servicio recibe este repo como el contexto adicional `commons`, instala la librería en una etapa y copia el artefacto a la etapa donde compila:

```dockerfile
FROM maven:3.9.16-eclipse-temurin-21 AS commons-repository
WORKDIR /commons
COPY --from=commons pom.xml ./
COPY --from=commons src/main ./src/main
RUN mvn --batch-mode --no-transfer-progress -Dmaven.repo.local=/repository -Dmaven.test.skip=true install

FROM maven:3.9.16-eclipse-temurin-21 AS build
WORKDIR /app
COPY --from=commons-repository /repository/co/techo /root/.m2/repository/co/techo
COPY pom.xml ./
COPY src ./src
RUN mvn --batch-mode --no-transfer-progress package -DskipTests
```

Las etapas `test` y de ejecución del servicio salen de `build`. Ninguna etapa puede llamarse `commons`, porque ese nombre es el del contexto. En el `pom.xml` del servicio:

```xml
<dependency>
    <groupId>co.techo</groupId>
    <artifactId>techo-java-commons</artifactId>
    <version>0.1.0</version>
</dependency>
```

Constrúyelo desde la carpeta del servicio, indicando dónde está este repo:

```sh
docker build --build-context commons=../../libs/techo-java-commons .
```

Esa forma no repite las pruebas de la librería: las ejecuta la CI de este repo. El `.dockerignore` de aquí también filtra el contexto, así que solo llegan `pom.xml`, `src/main` y `src/test`.

Aquí, `docker build -t techo-java-commons:0.1.0 .` ejecuta las pruebas y deja en la etapa final `repository` un repositorio Maven local en `/repository`, solo con esta librería. Esa imagen parte de `scratch`: sirve para copiar archivos, no para ejecutarse.

## API

Paquete base `co.techo.commons`.

| Paquete | Tipo | Qué ofrece |
| --- | --- | --- |
| `http` | `HeaderNames` | `TRACEPARENT`, `TRACESTATE`, `REQUEST_ID`, `CLIENT`, `REMOTE_USER`, `REMOTE_EMAIL`, `REMOTE_NAME`, `REMOTE_GROUPS`, `API_KEY`, `IDEMPOTENCY_KEY` |
| `http` | `ClientKind` | `WEB`, `ADMIN`, `BOT`, `JOB`; `value()`, `parse(String)` |
| `trace` | `Traceparent(traceId, parentId, flags)` | `parse`, `isValid`, `generate`, `child()`, `sampled()`, `value()` |
| `trace` | `RequestContext(requestId, traceparent, tracestate, client)` | `from(Function<String, String>)`, `isValidRequestId`; `tracestate` y `client` son `Optional` |
| `identity` | `UserIdentity(userId, email, name, groups)` | `from(Function<String, String>)` devuelve `Optional`; `hasGroup` |
| `identity` | `UserGroups` | `ADMINS`, `OWNERS`, `TENANTS`, `TECHNICIANS` |
| `error` | `ProblemDetails(type, title, status, detail, instance, code, requestId, errors)` | `MEDIA_TYPE`, `BLANK_TYPE`, `toMap()`; `type` e `instance` son `URI` |
| `error` | `FieldError(field, message)` | un error de un campo |
| `error` | `DomainException` | `status()`, `title()`, `code()`, `detail()`, `errors()`, `toProblemDetails(URI instance, String requestId)` |
| `error` | `ValidationException` | 400, `VALIDATION_ERROR`; `(errors)`, `(detail, errors)`, `(code, detail, errors)` |
| `error` | `UnauthenticatedException`, `ForbiddenException`, `NotFoundException`, `ConflictException`, `RuleViolationException` | 401, 403, 404, 409 y 422; `(detail)`, `(code, detail)` |
| `paging` | `PageRequest(page, size)` | `of(Integer, Integer)`, `parse(String, String)`, `offset()` como `long` |
| `paging` | `Page<T>(items, page, size, total)` | `of(items, request, total)`, `map` |
| `events` | `EventEnvelope<T>(eventId, eventType, version, occurredAt, requestId, traceparent, source, data)` | `create(eventType, source, data, context, clock)` con versión 1; valida `requestId` y `data` |
| `events` | `EventPublisher` | `void publish(EventEnvelope<?> event)` |

`eventId` es un `UUID` y `occurredAt` un `OffsetDateTime`. Los códigos por defecto de los otros errores son `UNAUTHENTICATED`, `FORBIDDEN`, `NOT_FOUND`, `CONFLICT` y `RULE_VIOLATION`.

## Lo que debe hacer tu adaptador

- La función que lee cabeceras no distingue mayúsculas y devuelve `null` si la cabecera no está. Sirven `HttpServletRequest::getHeader` o `HttpHeaders::getHeaderString` de JAX-RS. Si llegan varias cabeceras `tracestate`, entrégalas unidas con comas.
- `RequestContext` guarda el `traceparent` que llegó. En cada llamada saliente envía `context.traceparent().child().value()`, el `tracestate` si existe y `X-Request-Id`. Devuelve `X-Request-Id` en la respuesta.
- Para un mensaje consumido, arma el contexto así: `RequestContext.from(Map.of(HeaderNames.REQUEST_ID, event.requestId(), HeaderNames.TRACEPARENT, event.traceparent())::get)`.
- `UserIdentity.from` confía en lo que lee: úsalo con `gateway-headers`, y en los servicios con lo que propagan las APIs. Con `alb-oidc`, las APIs ignoran las `Remote-*` que lleguen y usan el constructor con los datos del token ya validado.
- Entrega un solo valor de `Remote-Groups`. La librería no puede saber si tu servidor unió dos cabeceras.
- La librería no cambia la codificación de `Remote-Name`: la decide tu servidor.
- Responde con el mismo código HTTP que `status`, con `ProblemDetails.MEDIA_TYPE` y serializando `toMap()`, que omite `instance` cuando no existe. Los errores que no son de dominio los arma tu adaptador con el constructor de `ProblemDetails`.
- `EventPublisher.publish` termina sin error solo si el evento quedó publicado; si no pudo, lanza una excepción no comprobada.

## Decisiones

| Decisión | Fuente y matices |
| --- | --- |
| `traceparent`: versión de 2 dígitos y `ff` prohibida; en la versión 00, 55 caracteres exactos, `trace-id` de 32 y `parent-id` de 16 que no sean todo ceros; solo hexadecimal en minúscula | [W3C-TRACE](https://www.w3.org/TR/trace-context/), secciones 3.2.2 y 3.2.4. En versiones superiores se leen los campos conocidos, se ignora lo demás y se reescribe como 00. La sección 3.2.4 pide comprobar que sean hexadecimales; exigir también ahí la minúscula aplica la gramática de la 3.2.2 |
| El único flag que se interpreta es `sampled`, con máscara. Los hijos y las versiones superiores ponen los demás en cero, y una traza generada empieza en 00 | [W3C-TRACE](https://www.w3.org/TR/trace-context/), secciones 3.2.2.5 y 4.3. El 00 inicial es lo que recomienda la 3.2.2.5.1 cuando la decisión de registrar se difiere |
| `tracestate` solo se lee con un `traceparent` válido. Si una entrada es inválida o se repite una clave, o hay más de 32 miembros, se descarta entero. Se quitan miembros vacíos y espacios | [W3C-TRACE](https://www.w3.org/TR/trace-context/), secciones 3.3 y 4.3. Matiz: la 4.3, que permite descartarlo entero, es informativa |
| Un `tracestate` de más de 512 caracteres se descarta entero, sin recortarlo. Se cuenta el valor tal como llega, con comas y espacios | Decisión propia del proyecto, igual en todos sus lenguajes. Matices de [W3C-TRACE](https://www.w3.org/TR/trace-context/), sección 3.3.1.5: pide propagar al menos 512 caracteres y documentar el máximo; si hay que recortar por tamaño, exige quitar entradas completas y recomienda empezar por las de más de 128 y seguir por las del final. Permite otras estrategias, pero las desaconseja con fuerza. Al descartarlo todo se pierden también las entradas que cabían |
| `X-Request-Id` admite de 1 a 128 letras ASCII, dígitos, `.`, `_` y `-`. Si no cumple o falta, se genera un UUID. No depende del `trace-id` | [DP-REQUEST-ID](https://github.com/Juferoga/techo/blob/main/arquitectura/referencias.md#25-decisiones-propias-del-proyecto). Como apoyo parcial, [REQID-HEROKU](https://devcenter.heroku.com/articles/http-request-id) también reemplaza los valores que no cumplen, con otra regla: de 20 a 200 caracteres entre letras, dígitos, `+`, `/`, `=` y `-` |
| El `userId` son hasta 128 caracteres ASCII visibles sin coma, para rechazar dos cabeceras unidas. Los grupos se separan por comas y distinguen mayúsculas | Decisión propia del proyecto |
| No hay identidad si una `Remote-*` trae controles ASCII o separadores de línea Unicode. Los caracteres de U+0080 a U+009F sí se aceptan: aparecen cuando un nombre en UTF-8 se lee como ISO-8859-1 | [IETF-RFC9110](https://www.rfc-editor.org/rfc/rfc9110.html), sección 5.5: CR, LF y NUL son peligrosos y los bytes `obs-text` deberían tratarse como datos opacos. Rechazar la identidad completa es Decisión propia del proyecto |
| Errores de dominio con `type` `about:blank` y el título como la frase HTTP en español | [IETF-RFC9457](https://www.rfc-editor.org/rfc/rfc9457.html), secciones 3.1 y 4.2.1. Matices: `about:blank` indica que no hay más significado que el del código HTTP y el consumidor debe identificar el problema por `type`, así que usar `code` para distinguir casos es una convención propia. La RFC permite traducir el título según `Accept-Language`; aquí siempre va en español |
| `code`, `requestId` y `errors` como extensiones; cada error lleva `field` y `message` | [IETF-RFC9457](https://www.rfc-editor.org/rfc/rfc9457.html), sección 3.2, permite extensiones. Su ejemplo de `errors` usa `detail` y `pointer`; la forma de aquí es Decisión propia del proyecto |
| `page` y `size` en texto solo admiten dígitos ASCII; un valor vacío es un error y la ausencia toma el valor por defecto | Decisión propia del proyecto |
| El `requestId` del sobre tiene la misma forma que `X-Request-Id`; aquí no se reemplaza, se rechaza | Decisión propia del proyecto: es una regla del sobre, igual en todos sus lenguajes |
| `data` es un objeto: un `Map`, un registro o un `ObjectNode` de Jackson 2 (esa clase exacta, reconocida por su nombre para no depender de la librería). Se rechaza lo demás: nulos, textos, números, booleanos, arreglos, colecciones, `Optional`, enumerados, otros nodos JSON y las clases que no sean registros. Límite: se mira el tipo de Java y no el JSON que resulta, ni las claves o los valores; un registro con una serialización propia podría escribir otra cosa. Tampoco se reconoce el `ObjectNode` de Jackson 3 | Decisión propia del proyecto: el contrato pide que `data` sea un objeto y esta es la forma de comprobarlo |
| `EventEnvelope.create` guarda un hijo del `traceparent` de la petición | [W3C-TRACE](https://www.w3.org/TR/trace-context/), sección 3.4, describe cambiar el `parent-id` al propagar por HTTP. Aplicarlo a mensajes es [DP-TRAZA-MENSAJES](https://github.com/Juferoga/techo/blob/main/arquitectura/referencias.md#25-decisiones-propias-del-proyecto) |

Los patrones del código están en [PATRONES.md](PATRONES.md).

## Maven wrapper e integración continua

El wrapper es la distribución de solo script (`only-script`) de la versión 3.3.4, con Maven 3.9.16 y la suma SHA-256 de su distribución. Se genera en un contenedor:

```sh
docker build --target wrapper --output type=local,dest=. .
```

Si cambias la versión de Maven, cambia también la suma en el `Dockerfile` y verifica la descarga contra lo que publica Apache. Si cambias la del wrapper, actualiza su `NOTICE` en `licenses/`.

`.github/workflows/ci.yml` llama a `java.yml` de `techo-ci` con `build-runtime: false`, en cada push a `main`, en los tags `dev-v*`, `staging-v*` y `v*` y en cada pull request. Solo verifica: no publica el artefacto.

## Licencia

Techo es un proyecto académico. El código y el contenido propio de este repo se publican bajo la [GNU General Public License, versión 2](LICENSE), sin versiones posteriores (SPDX `GPL-2.0-only`).

Quedan excluidos `mvnw`, `mvnw.cmd` y `.mvn/wrapper/maven-wrapper.properties`: son del Maven Wrapper de la Apache Software Foundation y se rigen por la Apache License 2.0. Los dos scripts se conservan sin cambios, con su cabecera. A esos tres archivos se aplican:

- [licenses/Apache-2.0.txt](licenses/Apache-2.0.txt): el texto completo de la licencia, tal como se publica en [apache.org](https://www.apache.org/licenses/LICENSE-2.0.txt).
- [licenses/Maven-Wrapper-NOTICE.txt](licenses/Maven-Wrapper-NOTICE.txt): el archivo `NOTICE` de la [distribución de fuentes del Maven Wrapper 3.3.4](https://downloads.apache.org/maven/wrapper/), de donde salen los scripts.

Los dos archivos de `licenses/` son textos de terceros y se copian sin modificar.
