# Trabajo Colaborativo — Ingeniería de Software · Grupo **Underwater**

> **Para cada integrante:** dale a tu IA (ChatGPT, Claude, Copilot, Gemini…) **este archivo + el tuyo**
> (`02-…`, `03-…` o `04-…`). Con eso tiene todo el contexto. Si tu IA tiene acceso al repositorio
> clonado (Copilot, Claude Code, Cursor), mejor: que lea también el código base.

## 1. Integrantes y reparto

| # | Integrante | Rol Scrum | Módulo de código | Sección del documento |
|---|---|---|---|---|
| 1 | **Jose Antonio Quintero Herrera** | Scrum Master + integrador | Base del proyecto (entidades, BD, errores, Docker), integración final | Portada, problemática, justificación, objetivos, gestión Scrum, conclusiones, bibliografía, ensamblado |
| 2 | **Juan Sebastián Díaz González** | Developer | **Insumos e inventario** (`/api/v1/insumos`) | Elicitación, requisitos (RF/RNF), reglas de negocio, **casos de uso** |
| 3 | **Juan José Puello Valdez** | Developer | **Productos y recetas** (`/api/v1/productos`) | **Diagrama entidad-relación**, diccionario de datos, **diseño arquitectónico**, SOLID/código limpio |
| 4 | **Isaac David Vásquez Ramos** | Developer | **Ventas y reportes** (`/api/v1/ventas`) | **Diagramas de componentes y despliegue**, Docker, pruebas (JUnit + Postman), manual de usuario |

Product Owner: la dueña de la pizzería (se simula en el documento).

## 2. El proyecto

**Empresa:** *Pizzería La Bahía*, pizzería de barrio en Cartagena.
**Problema:** lleva el inventario en hojas de papel. No sabe cuánto queso, harina o salsa le queda,
se queda sin insumos en plena venta y al cerrar no puede explicar las diferencias.
**Solución:** un microservicio **API REST (JSON)** en **Java 21 + Spring Boot 3.3.5 + PostgreSQL**, que:
- controla los **insumos** y su stock, con historial de movimientos (kardex) y alertas de stock bajo;
- define los **productos** del menú con su **receta** (cuánto insumo consume cada unidad);
- registra **ventas** que **descuentan** los insumos según la receta, y **anulaciones** que los devuelven.

Requisitos del PDF que cubrimos: Scrum, casos de uso, ER, arquitectura, componentes y despliegue,
JUnit, SOLID/código limpio, Docker, Postman, GitHub, documento ≥ 5000 palabras (Times New Roman 12,
interlineado 1.5, APA) y sustentación.

## 3. Repositorio y forma de trabajo (OBLIGATORIO — la rúbrica evalúa el trabajo colaborativo)

- Repo: `https://github.com/jquinteroh2-ops/underwater-pizzeria-api` (Jose lo crea y los invita como colaboradores; acepten la invitación por correo).
- **Cada quien sube su trabajo con SU PROPIA cuenta de GitHub.** El profesor revisa los commits de cada uno.
- Cada quien trabaja en **su rama** y abre un **Pull Request** a `main`; Jose revisa y hace merge.

```bash
git clone https://github.com/jquinteroh2-ops/underwater-pizzeria-api.git
cd underwater-pizzeria-api
git checkout -b feature/<tu-modulo>        # feature/insumos | feature/productos | feature/ventas
# ... trabajar ...
git add .
git commit -m "feat(insumos): servicio de entradas de inventario"
git push -u origin feature/<tu-modulo>
# En GitHub: "Compare & pull request" → base: main
```

- Cada uno sigue el **Plan EXACTO de commits** de su archivo (12–15 commits, mensajes ya escritos), con prefijo:
  `feat:`, `test:`, `fix:`, `refactor:`, `docs:`. Nada de un solo commit gigante.
- **Solo toca los archivos de tu módulo.** Los archivos de la base (entidades, repositorios, excepciones,
  `pom.xml`, Docker) son de Jose: si necesitas cambiar algo ahí, avísale por el grupo.
- Tablero Scrum: pestaña **Projects** del repo (Jose crea las historias como *Issues*). Muevan su tarjeta
  a *In progress* / *Done* y referencien el issue en el commit o PR (`Closes #4`).

## 4. Cronograma (entrega 4 de diciembre 23:59 · sustentación 5 de diciembre)

| Fecha | Qué |
|---|---|
| **2 dic (mañana)** | Jose sube la base al repo (compila, Docker listo, entidades y repositorios). |
| **2–3 dic** | Cada uno programa su módulo + pruebas JUnit + peticiones Postman → PR. |
| **3 dic (noche)** | Cada uno sube su sección del documento (`docs/secciones/…md`) + diagramas (PNG). |
| **4 dic** | Jose integra, corre todo en Docker, arma el documento final en Word/PDF y lo entrega. |
| **5 dic** | Sustentación: cada uno explica su módulo y su sección (≈ 3–4 min por persona). |

## 5. Convenciones técnicas comunes (para que todo compile junto)

- Paquete raíz: **`co.labahia.api`**. Estructura:

```
src/main/java/co/labahia/api/
├── controller/        InsumoController (JS) · ProductoController (JJ) · VentaController (Isaac)
├── service/           interfaces (InsumoService, InventarioService, ProductoService, VentaService)
│   │                  + MovimientoStockService (BASE, la usa Ventas)
│   └── impl/          implementaciones @Service @Transactional
├── repository/        BASE: InsumoRepository, ProductoRepository, VentaRepository, MovimientoInventarioRepository
├── domain/model/      BASE: Insumo, Producto, LineaReceta, Venta, DetalleVenta, MovimientoInventario, enums
├── domain/exception/  BASE: RecursoNoEncontradoException, RecursoDuplicadoException, ReglaNegocioException, StockInsuficienteException
├── dto/               InsumoDtos (JS) · ProductoDtos (JJ) · VentaDtos (Isaac) · ErrorResponse (BASE)
├── mapper/            InsumoMapper (JS) · ProductoMapper (JJ) · VentaMapper (Isaac)
└── config/            BASE: GlobalExceptionHandler, OpenApiConfig, DatosIniciales
```

- DTO = `record` de Java con Bean Validation (`@NotBlank`, `@Positive`, …).
- Controladores **sin lógica**: reciben DTO → llaman al servicio (por su **interfaz**) → devuelven DTO.
- Inyección **por constructor** (nada de `@Autowired` en atributos).
- Los servicios lanzan las excepciones de `domain.exception`; el `GlobalExceptionHandler` las convierte:

| Excepción | HTTP |
|---|---|
| `RecursoNoEncontradoException(String recurso, Long id)` | 404 |
| `RecursoDuplicadoException(String mensaje)` | 409 |
| `StockInsuficienteException(String mensaje)` (hereda de ReglaNegocio) | 409 |
| `ReglaNegocioException(String mensaje)` | 422 |
| Error de validación del DTO (`@Valid`) | 400 |

Formato de error: `{"status","error","mensaje","ruta","fecha","detalles"}`.

### 5.1 Entidades de la base (ya existen — NO las reescriban, úsenlas)

```java
enum UnidadMedida { GRAMO, MILILITRO, UNIDAD }
enum EstadoVenta { CONFIRMADA, ANULADA }
enum TipoMovimiento { INICIAL, ENTRADA, VENTA, ANULACION, AJUSTE }

class Insumo {   // tabla insumos
  Insumo(String nombre, String categoria, UnidadMedida unidad, BigDecimal stockMinimo)
  BigDecimal ingresar(BigDecimal cantidad)      // suma; >0 o ReglaNegocioException (RN-08)
  BigDecimal descontar(BigDecimal cantidad)     // resta; StockInsuficienteException si no alcanza (RN-01)
  BigDecimal ajustarA(BigDecimal cantidadReal)  // fija la cantidad contada (no negativa)
  boolean alcanzaPara(BigDecimal cantidad)
  boolean enAlerta()                            // cantidadActual <= stockMinimo (RN-04)
  void actualizarDatos(String nombre, String categoria, BigDecimal stockMinimo)
  void desactivar()
  getters: getId, getNombre, getCategoria, getUnidad, getCantidadActual, getStockMinimo, isActivo, getActualizadoEn
}

class LineaReceta {   // tabla lineas_receta (producto_id, insumo_id únicos)
  LineaReceta(Insumo insumo, BigDecimal cantidadPorUnidad)   // > 0
  getters: getId, getProducto, getInsumo, getCantidadPorUnidad
}

class Producto {   // tabla productos
  Producto(String nombre, String categoria, BigDecimal precio)   // precio > 0
  void definirReceta(List<LineaReceta> lineas)   // reemplaza la receta; no repite insumos
  void verificarVendible()                       // ReglaNegocio si inactivo o sin receta (RN-05)
  void actualizarDatos(String nombre, String categoria, BigDecimal precio)
  void desactivar()
  getters: getId, getNombre, getCategoria, getPrecio, isActivo, getReceta (List<LineaReceta>, solo lectura)
}

class Venta {   // tabla ventas
  Venta(String cajero)
  void agregarDetalle(Producto producto, int cantidad)   // guarda nombre y precio del momento; suma al total
  void anular(String motivo)                             // una sola vez, motivo >= 5 caracteres (RN-03)
  getters: getId, getFecha (OffsetDateTime), getCajero, getEstado, getTotal, getMotivoAnulacion, getAnuladaEn, getDetalles
}

class DetalleVenta {   // tabla detalles_venta
  getters: getId, getProducto, getNombreProducto, getCantidad, getPrecioUnitario, getSubtotal()
}

class MovimientoInventario {   // tabla movimientos_inventario (kardex)
  MovimientoInventario(Insumo insumo, TipoMovimiento tipo, BigDecimal cantidad, String motivo, Long ventaId)
  // cantidad: positiva si entra, negativa si sale; el saldo se toma de insumo.getCantidadActual()
  getters: getId, getInsumo, getTipo, getCantidad, getSaldo, getMotivo, getVentaId, getFecha
}
```

### 5.2 Repositorios de la base

```java
InsumoRepository extends JpaRepository<Insumo, Long>
  boolean existsByNombreIgnoreCase(String nombre);
  boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
  List<Insumo> findByActivoTrueOrderByNombre();
  List<Insumo> findEnAlerta();                          // activos con cantidad <= mínimo
  Optional<Insumo> findByIdParaActualizar(Long id);     // con bloqueo PESSIMISTIC_WRITE

ProductoRepository extends JpaRepository<Producto, Long>
  boolean existsByNombreIgnoreCase(String nombre);
  boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
  List<Producto> findByActivoTrueOrderByNombre();

VentaRepository extends JpaRepository<Venta, Long>
  List<Venta> findByFechaBetweenOrderByFechaDesc(OffsetDateTime desde, OffsetDateTime hasta);
  List<Venta> findByFechaBetweenAndEstado(OffsetDateTime desde, OffsetDateTime hasta, EstadoVenta estado);

MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long>
  List<MovimientoInventario> findByInsumoIdOrderByFechaDescIdDesc(Long insumoId);
```

### 5.3 Contrato entre módulos (interfaz de la base)

```java
package co.labahia.api.service;
/** Lo que necesita Ventas del inventario (ISP: Ventas no depende de todo InventarioService). */
public interface MovimientoStockService {
    /** Cambia el stock de un insumo ya bloqueado y deja el movimiento en el kardex.
     *  cantidad > 0 entra (ingresar), cantidad < 0 sale (descontar). */
    void aplicarMovimiento(Insumo insumo, TipoMovimiento tipo, BigDecimal cantidad, String motivo, Long ventaId);
}
```
- **Juan Sebastián** la implementa (en `InventarioServiceImpl`).
- **Isaac** la usa desde `VentaServiceImpl` (en sus pruebas unitarias la simula con Mockito).

## 6. Reglas de negocio (todas)

| Id | Regla | Respuesta | Módulo |
|---|---|---|---|
| RN-01 | El stock de un insumo nunca queda negativo | 409 | Insumos |
| RN-02 | Una venta descuenta los insumos (receta × cantidad) en una sola transacción; si uno no alcanza, se rechaza toda la venta | 409 | Ventas |
| RN-03 | Una venta se anula una sola vez, con motivo (≥ 5 caracteres), y se devuelven los insumos | 422 | Ventas |
| RN-04 | Un insumo está en alerta cuando su cantidad ≤ stock mínimo | `GET /insumos/alertas` | Insumos |
| RN-05 | Un producto sin receta o inactivo no se puede vender | 422 | Productos/Ventas |
| RN-06 | Nombres de insumo y de producto únicos | 409 | Insumos/Productos |
| RN-07 | Todo cambio de stock queda en el kardex | `GET /insumos/{id}/movimientos` | Insumos |
| RN-08 | Las entradas de mercancía deben ser mayores que cero | 400 | Insumos |
| RN-09 | Disponibilidad = mínimo de (stock ÷ cantidad por unidad) entre los insumos de la receta | `GET /productos/{id}/disponibilidad` | Productos |

## 7. Cómo correr el proyecto

Requisitos: **JDK 21**, **Docker Desktop**, **Postman**. Maven es opcional: el repo trae el *wrapper*;
si no tienes Maven, en todos los comandos cambia `mvn` por `./mvnw` (Git Bash/Linux/Mac) o `mvnw.cmd` (CMD/PowerShell).

```bash
mvn test                      # pruebas JUnit (usan H2 en memoria, no necesitan Docker)
docker compose up --build     # PostgreSQL (puerto 5433) + API (puerto 8080)
```
- Swagger: http://localhost:8080/swagger-ui.html
- Salud: http://localhost:8080/actuator/health

## 8. Documento escrito (≥ 5000 palabras entre todos)

Cada uno escribe su sección en **Markdown** dentro de `docs/secciones/` y sus diagramas en PNG en
`docs/diagramas/`. Jose las une en el Word final (Times New Roman 12, interlineado 1.5, APA 7).

| Archivo | Autor | Palabras mínimas |
|---|---|---|
| `01-introduccion-problematica-objetivos.md`, `02-gestion-scrum.md`, `07-conclusiones.md` | Jose | 1600 |
| `03-requisitos-y-casos-de-uso.md` | Juan Sebastián | 1300 |
| `04-modelo-datos-y-arquitectura.md` | Juan José | 1300 |
| `05-componentes-despliegue-pruebas.md` + `06-manual-de-usuario.md` | Isaac | 1300 |

Reglas de redacción para todos:
- Texto **propio y redactado en prosa** (no solo viñetas). Que tu IA lo escriba, pero **léelo y ajústalo**: lo vas a sustentar.
- Citas en **APA 7** dentro del texto, p. ej. *(Sommerville, 2016)*, y al final de tu sección una lista
  **"Referencias usadas"** con las fuentes completas (Jose las une en la bibliografía). Solo fuentes reales
  (libros, documentación oficial de Spring, Docker, Scrum Guide, etc.).
- Cada figura con número y título: *Figura N. Diagrama de …* y una o dos frases que la expliquen.
- Diagramas: con **PlantUML**, **Mermaid**, **draw.io** o **StarUML**; exportados a PNG. Sube también el código fuente del diagrama si lo hay (`.puml`, `.mmd`, `.drawio`).

## 9. Video (lo pide el profesor: **video + trabajo + sustentación el 5 de diciembre**)

Un solo video del grupo, de **12–16 minutos**, armado por Jose con los clips de cada uno.
**Cada integrante graba SU parte** (cámara en una esquina + pantalla, voz propia; OBS o la grabadora de
Windows `Win + Alt + R`), en 1080p, y la sube a la carpeta compartida a más tardar el **4 de diciembre a las 12:00 m**.
Nombre del archivo: `video-<nombre>.mp4`.

| Orden | Quién | Duración | Qué muestra |
|---|---|---|---|
| 1 | Jose | 3–4 min | Presentación del grupo, la empresa y el problema, objetivos, Scrum (tablero de GitHub, sprints, issues), arquitectura general y repositorio |
| 2 | Juan Sebastián | 3 min | Requisitos, reglas de negocio, casos de uso; código y demo de **insumos** (crear, entrada, kardex, alertas) en Swagger/Postman; sus pruebas JUnit en verde |
| 3 | Juan José | 3 min | Diagrama ER, arquitectura en capas y SOLID; código y demo de **productos** (crear con receta, disponibilidad); sus pruebas JUnit |
| 4 | Isaac | 3–4 min | Componentes y despliegue; `docker compose up --build`; demo de **ventas** (vender → el stock baja → anular → vuelve, venta sin stock = 409, resumen); Runner de Postman y `mvn test` en verde |
| 5 | Jose | 1 min | Resultados, conclusiones y cierre |

Reglas del clip: se presenta con nombre al inicio, habla con sus palabras (no leer el documento),
muestra la pantalla **de su propio computador** con el proyecto corriendo, sin música de fondo.
El guion de cada uno está al final de su archivo.
