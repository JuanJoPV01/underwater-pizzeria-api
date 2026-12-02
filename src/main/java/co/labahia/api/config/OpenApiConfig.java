package co.labahia.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentación OpenAPI/Swagger disponible en /swagger-ui.html. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI laBahiaOpenApi() {
        return new OpenAPI().info(new Info()
                .title("API Pizzería La Bahía — Inventario y ventas")
                .version("1.0.0")
                .description("API REST (JSON) para controlar el inventario de insumos, las recetas de los productos "
                        + "y las ventas de la pizzería Pizzería La Bahía (Cartagena). Cada venta descuenta los insumos según "
                        + "la receta y cada anulación los devuelve; todo cambio queda en el kardex.")
                .contact(new Contact().name("Grupo Underwater — Ingeniería de Software, Universidad de Cartagena")));
    }
}
