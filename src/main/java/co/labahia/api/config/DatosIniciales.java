package co.labahia.api.config;

import co.labahia.api.domain.model.UnidadMedida;
import co.labahia.api.dto.InsumoDtos.CrearInsumoRequest;
import co.labahia.api.dto.ProductoDtos.CrearProductoRequest;
import co.labahia.api.dto.ProductoDtos.LineaRecetaRequest;
import co.labahia.api.repository.InsumoRepository;
import co.labahia.api.service.InsumoService;
import co.labahia.api.service.ProductoService;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Carga un catálogo de ejemplo de Pizzería La Bahía si la base está vacía (se apaga con app.datos-iniciales=false). */
@Component
@ConditionalOnProperty(name = "app.datos-iniciales", havingValue = "true", matchIfMissing = true)
public class DatosIniciales implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DatosIniciales.class);

    private final InsumoRepository insumos;
    private final InsumoService insumoService;
    private final ProductoService productoService;

    public DatosIniciales(InsumoRepository insumos, InsumoService insumoService, ProductoService productoService) {
        this.insumos = insumos;
        this.insumoService = insumoService;
        this.productoService = productoService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (insumos.count() > 0) {
            return;
        }
        Map<String, Long> id = new HashMap<>();
        Object[][] datos = {
                {"Harina de trigo", "Secos", UnidadMedida.GRAMO, 25000, 5000},
                {"Queso mozzarella", "Lácteos", UnidadMedida.GRAMO, 8000, 2000},
                {"Salsa napolitana", "Salsas", UnidadMedida.MILILITRO, 6000, 1500},
                {"Jamón", "Carnes frías", UnidadMedida.GRAMO, 3000, 800},
                {"Piña en almíbar", "Frutas", UnidadMedida.GRAMO, 2500, 600},
                {"Pepperoni", "Carnes frías", UnidadMedida.GRAMO, 1800, 500},
                {"Pollo desmechado", "Carnes", UnidadMedida.GRAMO, 2000, 600},
                {"Champiñones", "Verduras", UnidadMedida.GRAMO, 1200, 400},
                {"Caja pizza mediana", "Empaques", UnidadMedida.UNIDAD, 60, 20},
                {"Gaseosa 400 ml", "Bebidas", UnidadMedida.UNIDAD, 48, 12},
        };
        for (Object[] d : datos) {
            id.put((String) d[0], insumoService.crear(new CrearInsumoRequest((String) d[0], (String) d[1],
                    (UnidadMedida) d[2], BigDecimal.valueOf((int) d[3]), BigDecimal.valueOf((int) d[4]))).id());
        }
        crearPizza("Pizza Hawaiana mediana", 32000, id, Map.of("Jamón", 120, "Piña en almíbar", 100));
        crearPizza("Pizza Pepperoni mediana", 34000, id, Map.of("Pepperoni", 90));
        crearPizza("Pizza Pollo y champiñones mediana", 36000, id, Map.of("Pollo desmechado", 130, "Champiñones", 70));
        productoService.crear(new CrearProductoRequest("Gaseosa 400 ml", "Bebidas", BigDecimal.valueOf(4000),
                List.of(new LineaRecetaRequest(id.get("Gaseosa 400 ml"), BigDecimal.ONE))));
        LOG.info("Datos iniciales de Pizzería La Bahía cargados: {} insumos y 4 productos.", datos.length);
    }

    /** Toda pizza mediana lleva la base (masa, salsa, queso y caja) más sus ingredientes propios. */
    private void crearPizza(String nombre, int precio, Map<String, Long> id, Map<String, Integer> ingredientes) {
        List<LineaRecetaRequest> receta = new java.util.ArrayList<>(List.of(
                new LineaRecetaRequest(id.get("Harina de trigo"), BigDecimal.valueOf(250)),
                new LineaRecetaRequest(id.get("Salsa napolitana"), BigDecimal.valueOf(80)),
                new LineaRecetaRequest(id.get("Queso mozzarella"), BigDecimal.valueOf(150)),
                new LineaRecetaRequest(id.get("Caja pizza mediana"), BigDecimal.ONE)));
        ingredientes.forEach((insumo, gramos) -> receta.add(new LineaRecetaRequest(id.get(insumo), BigDecimal.valueOf(gramos))));
        productoService.crear(new CrearProductoRequest(nombre, "Pizzas", BigDecimal.valueOf(precio), receta));
    }
}
