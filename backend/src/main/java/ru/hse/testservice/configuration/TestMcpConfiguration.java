package ru.hse.testservice.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.json.jackson2.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.transport.DefaultServerTransportSecurityValidator;
import io.modelcontextprotocol.server.transport.WebMvcStatelessServerTransport;
import org.springframework.ai.mcp.server.common.autoconfigure.properties.McpServerStreamableHttpProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthentication;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.security.web.SecurityFilterChain;
import ru.hse.testservice.service.McpKeyService;

import java.util.List;
import java.util.Map;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "spring.ai.mcp.server", name = "enabled", matchIfMissing = true)
public class TestMcpConfiguration {
    public static final String AUTHOR_ID = "authorId";

    @Bean
    @Order(1)
    SecurityFilterChain mcpSecurity(HttpSecurity http, McpServerStreamableHttpProperties properties,
                                    McpKeyService keys) throws Exception {
        return http.securityMatcher(properties.getMcpEndpoint())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests.anyRequest().authenticated())
                .oauth2ResourceServer(server -> server.opaqueToken(opaque -> opaque.introspector(key -> {
                    var owner = keys.findOwner(key).orElseThrow(() -> new BadOpaqueTokenException("Invalid MCP key"));
                    return new DefaultOAuth2AuthenticatedPrincipal(Map.of("sub", owner.toString()), List.of());
                })))
                .build();
    }

    @Bean
    @ConditionalOnProperty(prefix = "spring.ai.mcp.server", name = "protocol", havingValue = "STATELESS")
    WebMvcStatelessServerTransport webMvcStatelessServerTransport(
            @Qualifier("mcpServerObjectMapper") ObjectMapper objectMapper,
            McpServerStreamableHttpProperties properties) {
        return WebMvcStatelessServerTransport.builder()
                .jsonMapper(new JacksonMcpJsonMapper(objectMapper))
                .messageEndpoint(properties.getMcpEndpoint())
                .securityValidator(DefaultServerTransportSecurityValidator.builder().build())
                .contextExtractor(request -> request.principal()
                        .filter(BearerTokenAuthentication.class::isInstance)
                        .map(principal -> McpTransportContext.create(Map.of(AUTHOR_ID, principal.getName())))
                        .orElse(McpTransportContext.EMPTY))
                .build();
    }
}
