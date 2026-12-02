# Tarea de **Isaac David Vásquez Ramos** — Módulo de Ventas y Reportes

> Lee primero `00-LEEME-PRIMERO-EQUIPO.md` (contexto, entidades, convenciones, git).
> Dale a tu IA **los dos archivos** y pégale el *prompt sugerido* del final.

Rama: **`feature/ventas`** · Endpoint base: **`/api/v1/ventas`** · Paquete: `co.labahia.api`

## 1. Qué te toca

1. **Código** del módulo de ventas: registrar, consultar, anular y resumen del día (DTOs, mapper, servicio, controlador).
2. **Pruebas JUnit** (unitarias con Mockito + de controlador con MockMvc).
3. **Peticiones Postman** de tu módulo.
4. **Sección del documento:** **diagramas de componentes y de despliegue**, Docker, resultados de **pruebas** (JUnit + Postman) y **manual de usuario** de la API.

Tu módulo es el que **une** a los otros dos: una venta usa los productos (de Juan José) y descuenta
inventario a través de `MovimientoStockService` (lo implementa Juan Sebastián). Mientras ellos terminan,
tus pruebas unitarias **simulan** esa interfaz con Mockito, así no dependes de nadie para avanzar.

## 2. Archivos que debes crear (solo estos)

```
src/main/java/co/labahia/api/
├── dto/VentaDtos.java
├── mapper/VentaMapper.java
├── service/VentaService.java
├── service/impl/VentaServiceImpl.java
└── controller/VentaController.java
src/test/java/co/labahia/api/
├── service/VentaServiceImplTest.java
└── controller/VentaControllerTest.java
postman/ventas.postman_collection.json
docs/secciones/05-componentes-despliegue-pruebas.md
docs/secciones/06-manual-de-usuario.md
docs/diagramas/componentes.png  (+ .puml / .drawio)
docs/diagramas/despliegue.png   (+ .puml / .drawio)
```

## 3. DTOs (`dto/VentaDtos.java`, clase `final` con records internos)

```java
public record ItemVentaRequest(@NotNull Long productoId,                  // 1
                               @NotNull @Min(1) @Max(200) Integer cantidad)  // 2
public record RegistrarVentaRequest(
    @NotBlank @Size(max = 80) String cajero,                  // "Caja 1 - Laura"
    @NotEmpty(message = "la venta debe tener al menos un producto") List<@Valid ItemVentaRequest> items)
public record AnularVentaRequest(@NotBlank @Size(min = 5, max = 200) String motivo)  // "El cliente canceló el pedido"
public record DetalleVentaResponse(Long productoId, String producto, int cantidad, BigDecimal precioUnitario,
                                   BigDecimal subtotal)
public record VentaResponse(Long id, OffsetDateTime fecha, String cajero, String estado, BigDecimal total,
                            String motivoAnulacion, List<DetalleVentaResponse> detalles)
public record ProductoVendido(String producto, long unidades, BigDecimal total)
public record ResumenDiaResponse(LocalDate fecha, long ventasConfirmadas, long ventasAnuladas,
                                 BigDecimal totalVendido, List<ProductoVendido> productos)
```
`mapper/VentaMapper.java`: clase `final` con `toResponse(Venta)`.

## 4. Servicio

```java
public interface VentaService {
    VentaResponse registrar(RegistrarVentaRequest request);
    VentaResponse obtener(Long id);
    List<VentaResponse> listarDelDia(LocalDate fecha);      // fecha null = hoy
    VentaResponse anular(Long id, AnularVentaRequest request);
    ResumenDiaResponse resumenDelDia(LocalDate fecha);      // fecha null = hoy
}
```

`VentaServiceImpl` (`@Service`) depende de: `VentaRepository`, `ProductoRepository`, `InsumoRepository`
y **`MovimientoStockService`** (interfaz de la base — NO de `InventarioServiceImpl`).

**`registrar` (RN-02, RN-05) — todo en un solo `@Transactional`:**
1. Por cada item: busca el producto (404 si no existe) y llama `producto.verificarVendible()` (RN-05).
2. Calcula el **consumo total por insumo**: suma `linea.cantidadPorUnidad × item.cantidad` de todas las
   líneas de todos los productos, agrupado por id de insumo (`Map<Long, BigDecimal>`). Así, si dos pizzas usan
   queso, se valida el total de queso, no cada una por separado.
3. Bloquea cada insumo con `insumoRepository.findByIdParaActualizar(id)` y verifica `insumo.alcanzaPara(total)`;
   si alguno no alcanza → `StockInsuficienteException` con el nombre del insumo (409) y **no se guarda nada**.
   Recorre los ids **ordenados** para evitar bloqueos cruzados entre dos cajas.
4. Crea `new Venta(cajero)`, `agregarDetalle(producto, cantidad)` por item, y la guarda (para tener id).
5. Por cada insumo: `movimientoStockService.aplicarMovimiento(insumo, TipoMovimiento.VENTA, total.negate(), "Venta #" + id, id)`.

**`anular` (RN-03):** busca la venta (404), `venta.anular(motivo)` (si ya estaba anulada → 422), y devuelve el
inventario: por cada insumo consumido, `aplicarMovimiento(insumo, ANULACION, total (positivo), "Anulación venta #id", id)`.
Reutiliza el método privado que calcula el consumo por insumo (no dupliques código).

**`listarDelDia` / `resumenDelDia`:** rango `[fecha 00:00, fecha+1 00:00)` en zona `America/Bogota`
(`fecha.atStartOfDay(ZoneId.of("America/Bogota")).toOffsetDateTime()`). El resumen cuenta confirmadas y
anuladas, suma `total` solo de las confirmadas y agrupa productos vendidos (unidades y total) ordenados de más a menos vendido.

## 5. Controlador (`VentaController`, `@RestController @RequestMapping("/api/v1/ventas")`, `@Tag`)

| Método | Ruta | Llama a | Respuesta |
|---|---|---|---|
| POST | `/` | `registrar` | **201** + `Location` / 409 sin stock / 422 producto no vendible |
| GET | `/{id}` | `obtener` | 200 / 404 |
| GET | `/?fecha=AAAA-MM-DD` | `listarDelDia` | 200 |
| POST | `/{id}/anulacion` | `anular` | 200 / 422 |
| GET | `/resumen?fecha=AAAA-MM-DD` | `resumenDelDia` | 200 |

`@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha`.
**Ojo:** declara `/resumen` de forma que no choque con `/{id}` (con `@GetMapping("/resumen")` Spring lo resuelve bien porque la ruta literal tiene prioridad).

## 6. Pruebas JUnit (mínimo 10)

`VentaServiceImplTest` (Mockito; `MovimientoStockService` es `@Mock`):
1. registrar venta válida calcula el total y llama `aplicarMovimiento` con cantidades negativas.
2. dos productos que usan el mismo insumo → se valida la **suma** del consumo.
3. sin stock suficiente → `StockInsuficienteException` y **no** se llama `ventaRepository.save` ni `aplicarMovimiento`.
4. producto inactivo o sin receta → `ReglaNegocioException`.
5. producto inexistente → `RecursoNoEncontradoException`.
6. anular devuelve el inventario (cantidades positivas, tipo ANULACION).
7. anular dos veces → `ReglaNegocioException`.
8. resumen suma solo las confirmadas.

`VentaControllerTest` (`@WebMvcTest` + `@MockBean`):
9. POST válido → 201.
10. POST con `items` vacío → 400.
11. POST `/{id}/anulacion` con motivo corto → 400.

Cuando Juan Sebastián y Juan José hayan hecho merge, añade **`VentaFlujoIntegracionTest`**
(`@SpringBootTest @AutoConfigureMockMvc`, usa H2): crea insumo → crea producto → vende → verifica que el stock bajó →
anula → verifica que volvió. Es la prueba piloto de punta a punta que pide la rúbrica.

## 7. Postman (`postman/ventas.postman_collection.json`)

Carpeta **"Ventas"**, `{{baseUrl}} = http://localhost:8080/api/v1`. Flujo: registrar venta → obtener →
listar del día → resumen → anular → anular otra vez (422) → venta con cantidad enorme (409 sin stock) →
venta sin items (400). *Tests* de status y, en registrar, que `total > 0`; guardar `ventaId`. Exportar v2.1.
Capturas en `docs/capturas/ventas-*.png` (incluye una del *Collection Runner* con todo en verde).

## 8. Tus secciones del documento (≥ 1300 palabras entre las dos)

`docs/secciones/05-componentes-despliegue-pruebas.md`:
1. **Diagrama de componentes** (Figura, UML): componentes `InsumoController`, `ProductoController`, `VentaController`
   → interfaces de servicio (`InsumoService`, `InventarioService`, `ProductoService`, `VentaService`, `MovimientoStockService`)
   → implementaciones → repositorios JPA → BD; `GlobalExceptionHandler` y `OpenAPI/Swagger` como componentes transversales.
   Muestra interfaces *provistas/requeridas* (notación de "bola y socket").
2. **Diagrama de despliegue** (Figura, UML): nodo *Equipo del cliente (Postman / navegador)* → HTTP 8080 →
   nodo *Docker host* con dos contenedores: `api` (eclipse-temurin:21-jre, artefacto `pizzeria-labahia-api.jar`)
   y `db` (postgres:17-alpine, volumen `pgdata`), conectados por JDBC 5432 en la red de compose.
3. **Despliegue con Docker**: explica el `Dockerfile` multi-etapa (compila con Maven y corre solo con el JRE,
   usuario no root, healthcheck) y el `compose.yaml` (servicios, variables, `depends_on` con healthcheck). Comandos y capturas.
4. **Pruebas**: estrategia (pirámide de pruebas: unitarias → controlador → integración → funcionales Postman),
   tabla con todas las pruebas JUnit del equipo (nombre, qué valida, resultado), captura de `mvn test` en verde y
   del reporte JaCoCo (`target/site/jacoco/index.html`); tabla de la colección Postman (petición, esperado, obtenido) y captura del Runner.
5. **Referencias usadas** (APA 7), p. ej.: Docker Inc. (2024). *Docker documentation*. https://docs.docker.com/;
   VMware. (2024). *Spring Boot reference documentation* (3.3). https://docs.spring.io/spring-boot/;
   The JUnit Team. (2024). *JUnit 5 user guide*. https://junit.org/junit5/docs/current/user-guide/;
   Fowler, M. (2012). *TestPyramid*. https://martinfowler.com/bliki/TestPyramid.html

`docs/secciones/06-manual-de-usuario.md` (la rúbrica pide manual con **operatividad y arquitectura**):
requisitos, cómo levantarla con Docker, cómo abrir Swagger, cómo importar la colección Postman, y un recorrido
paso a paso del día de la pizzería: registrar insumos → crear producto con receta → ver disponibilidad →
vender → ver alertas → anular → ver kardex y resumen. Cada paso con el JSON de ejemplo y la captura de la respuesta.
Tabla de códigos de error y qué significan para el usuario.

## 9. Plan EXACTO de commits (15 commits, en este orden)

**Antes de empezar (una sola vez):**
```bash
git config --global user.name  "Isaac David Vásquez Ramos"
git config --global user.email "<el correo de TU cuenta de GitHub>"
git clone https://github.com/jquinteroh2-ops/underwater-pizzeria-api.git
cd underwater-pizzeria-api
git checkout -b feature/ventas
mvn -q compile        # la base debe compilar antes de tocar nada
```

**Rutina de CADA commit** (no saltarse la verificación):
```bash
<verificación del commit>          # si falla, se corrige ANTES de hacer commit
git add <solo los archivos del commit>
git commit -m "<mensaje exacto>"
git push -u origin feature/ventas  # push después de cada commit
```
Reglas: un commit = solo los archivos indicados · mensajes **exactos** de la tabla · **sin** líneas
`Co-Authored-By` ni menciones a IA · nunca `git push --force` · nunca commitear `target/`.

**Commits 1–11 y 13–15: no dependen de nadie.** El **12** se hace cuando insumos y productos ya estén en `main`.

| # | Archivos (crear o modificar) | Qué contiene | Verificación | Mensaje del commit |
|---|---|---|---|---|
| 1 | `src/main/java/co/labahia/api/dto/VentaDtos.java` | Los 7 records de la §3 con validaciones y `@Schema` | `mvn -q compile` | `feat(ventas): DTOs de ventas, anulación y resumen` |
| 2 | `mapper/VentaMapper.java` | `toResponse(Venta)` con sus detalles | `mvn -q compile` | `feat(ventas): mapper de venta a DTO` |
| 3 | `service/VentaService.java` | Interfaz de la §4 con Javadoc | `mvn -q compile` | `feat(ventas): interfaz del servicio de ventas` |
| 4 | `service/impl/VentaServiceImpl.java` | `registrar` + `obtener` + método privado `consumoPorInsumo(Venta o items)` (RN-02, RN-05, bloqueo en orden de id). Los demás métodos lanzan `UnsupportedOperationException` por ahora | `mvn -q compile` | `feat(ventas): registro atómico de ventas con descuento de inventario` |
| 5 | `src/test/.../service/VentaServiceImplTest.java` | Pruebas 1–5 de la §6 (`MovimientoStockService` como `@Mock`) | `mvn -q test` | `test(ventas): pruebas unitarias del registro de ventas` |
| 6 | `service/impl/VentaServiceImpl.java` | `anular` (RN-03) reutilizando `consumoPorInsumo` | `mvn -q compile` | `feat(ventas): anulación con devolución de inventario` |
| 7 | `VentaServiceImplTest.java` | Pruebas 6–7 de la §6 | `mvn -q test` | `test(ventas): pruebas de anulación de ventas` |
| 8 | `VentaServiceImpl.java` + `VentaServiceImplTest.java` | `listarDelDia` y `resumenDelDia` (zona America/Bogota) + prueba 8 | `mvn -q test` | `feat(ventas): listado y resumen de ventas del día` |
| 9 | `controller/VentaController.java` | Los 5 endpoints de la §5 | `mvn -q compile` | `feat(ventas): controlador REST /api/v1/ventas` |
| 10 | `src/test/.../controller/VentaControllerTest.java` | Pruebas 9–11 de la §6 | `mvn -q test` (todo en verde) | `test(ventas): pruebas del controlador con MockMvc` |
| 11 | `docs/secciones/05-componentes-despliegue-pruebas.md` + `docs/diagramas/componentes.puml/.png` + `docs/diagramas/despliegue.puml/.png` | Puntos 1–3 de la §8 (componentes, despliegue, Docker) | ≥ 650 palabras; los 2 PNG se ven bien | `docs(despliegue): diagramas de componentes y despliegue con Docker` |
| 12 | Primero `git fetch origin && git merge origin/main`. Luego `src/test/.../controller/VentaFlujoIntegracionTest.java` | Prueba piloto de punta a punta de la §6 (insumo → producto → venta → stock baja → anular → stock vuelve) | `mvn -q test` (TODAS las pruebas del equipo en verde) | `test(ventas): prueba de integración del flujo venta y anulación` |
| 13 | `postman/ventas.postman_collection.json`, `docs/capturas/ventas-*.png` | Colección de la §7 + capturas (incluida la del Runner) | `docker compose up --build` y correr la colección: todo en verde | `test(postman): colección de pruebas funcionales de ventas` |
| 14 | `docs/secciones/05-componentes-despliegue-pruebas.md` | Puntos 4–5 de la §8 (tabla de pruebas JUnit y Postman, capturas de `mvn test` y JaCoCo, referencias) | Sección 05 completa ≥ 900 palabras | `docs(pruebas): estrategia y resultados de pruebas JUnit y Postman` |
| 15 | `docs/secciones/06-manual-de-usuario.md` | Manual de usuario completo (§8) | Seguir el manual paso a paso con Docker y que funcione; 05 + 06 ≥ 1300 palabras | `docs(manual): manual de usuario de la API` |

**Al terminar el commit 15 — abrir el Pull Request:**
```bash
git fetch origin && git merge origin/main
mvn -q test
git push
```
En GitHub: *Compare & pull request* → base `main` ← `feature/ventas`.
Título: `Módulo de ventas, reportes, despliegue y manual`. Descripción: endpoints, pruebas, cómo probar y `Closes #<issue>`.
Correcciones pedidas en la revisión: un commit por cada una, `fix(ventas): <qué se corrigió>`.

**Checklist final:** 15 commits propios visibles en GitHub · `mvn test` en verde · flujo vender → anular probado en Postman · PR abierto · 2 secciones y 2 diagramas subidos.

## 10. Prompt sugerido para tu IA

```
IMPORTANTE: trabajaremos COMMIT POR COMMIT siguiendo la tabla "Plan EXACTO de commits" (sección 9).
En cada respuesta dame SOLO el commit que te pida: el contenido COMPLETO de cada archivo de ese commit,
el comando de verificación y los comandos git exactos (git add de esos archivos, git commit -m con el
mensaje EXACTO de la tabla, git push). Sin Co-Authored-By ni menciones a IA. No adelantes commits.
Si la verificación falla, te pego el error y lo corregimos antes de hacer el commit.
Empecemos por el commit 1.

Eres un desarrollador senior Java/Spring Boot. Te adjunto dos archivos: el contexto del equipo
(00-LEEME-PRIMERO-EQUIPO.md) y mi tarea (04-ISAAC-ventas-reportes.md).
El proyecto base ya existe (Spring Boot 3.3.5, Java 21, paquete co.labahia.api) con las entidades,
repositorios, excepciones y la interfaz MovimientoStockService descritos en el 00: NO los reescribas,
úsalos tal cual. Genera, archivo por archivo y completos, todos los archivos de la sección 2 de mi tarea,
siguiendo exactamente las firmas, reglas y respuestas HTTP indicadas (venta atómica, consumo agrupado
por insumo, bloqueo en orden de id), con código limpio y SOLID, Javadoc breve en español. Luego genera
las pruebas JUnit 5 + Mockito + MockMvc de la sección 6 y la colección Postman v2.1 de la sección 7.
Al final, redacta mis dos secciones del documento (sección 8) en español, en prosa académica, mínimo
1300 palabras en total, con citas APA 7 reales, y los diagramas de componentes y despliegue en PlantUML.
```

## 11. Tu parte del video (≈ 3 min) — ver tabla en el 00 §9

Graba tu clip `video-isaac-david.mp4` **después** de terminar tus commits, con el proyecto corriendo en tu computador.
Guion (dilo con tus palabras):
1. (20 s) "Soy Isaac David Vásquez Ramos y desarrollé el módulo de ventas, el despliegue y las pruebas."
2. (50 s) Muestra los diagramas de componentes y de despliegue; explica el `Dockerfile` multi-etapa y el `compose.yaml`.
3. (20 s) Ejecuta `docker compose up --build` y abre `/actuator/health`.
4. (40 s) Muestra en el editor `VentaServiceImpl.registrar`: transacción única, consumo agrupado por insumo y uso de la interfaz `MovimientoStockService`.
5. (60 s) Demo en Postman: ver stock de un insumo → vender → el stock bajó → anular → el stock volvió → venta enorme (409 stock insuficiente) → resumen del día.
6. (20 s) Collection Runner en verde y `mvn test` con todas las pruebas del equipo en verde.

Súbelo a la carpeta compartida del grupo antes del **4 de diciembre 12:00 m** y avisa por el chat.
