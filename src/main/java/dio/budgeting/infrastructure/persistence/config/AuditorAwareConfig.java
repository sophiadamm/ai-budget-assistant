package dio.budgeting.infrastructure.persistence.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class AuditorAwareConfig {

    @Bean
    public AuditorAware<String> auditorAware() {
        return () -> {
            // 1. Pega o contexto da requisição atual
            var requestAttributes = RequestContextHolder.getRequestAttributes();

            // 2. Verifica se a chamada veio da web
            if (requestAttributes instanceof ServletRequestAttributes servletAttributes) {
                HttpServletRequest request = servletAttributes.getRequest();

                // 3. Procura pelo cabeçalho customizado
                String userId = request.getHeader("X-User-Id");

                if (userId != null && !userId.isBlank()) {
                    return Optional.of(userId); // Retorna quem a requisição disse que é
                }
            }

            // 4. Se não mandou o cabeçalho, ou se foi um processo interno, fica anônimo
            return Optional.of("usuario_anonimo");
        };
    }
}
