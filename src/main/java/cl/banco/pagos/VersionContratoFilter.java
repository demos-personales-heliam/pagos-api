package cl.banco.pagos;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.microprofile.config.ConfigProvider;

/**
 * Cada respuesta declara qué versión del contrato implementa este build.
 * El valor sale de contrato.version en application.properties; el pipeline lo verifica.
 */
@Provider
public class VersionContratoFilter implements ContainerResponseFilter {

    @Override
    public void filter(ContainerRequestContext request, ContainerResponseContext response) {
        String version = ConfigProvider.getConfig()
                .getOptionalValue("contrato.version", String.class)
                .orElse("desconocida");
        response.getHeaders().putSingle("X-Contract-Version", version);
    }
}
