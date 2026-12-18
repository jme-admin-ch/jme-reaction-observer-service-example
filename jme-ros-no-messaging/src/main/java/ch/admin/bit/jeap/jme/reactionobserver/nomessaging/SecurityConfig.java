package ch.admin.bit.jeap.jme.reactionobserver.nomessaging;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * The OAuth2 client the service reports its reactions with brings Spring Security, which would secure every endpoint
 * of a service without a security configuration of its own. Like the other services of the demo system, the price
 * service leaves its API open; the Actuator endpoints stay secured by the jEAP monitoring starter.
 */
@Configuration
class SecurityConfig {

    @Bean
    SecurityFilterChain openApiSecurityFilterChain(HttpSecurity http) {
        return http.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .csrf(AbstractHttpConfigurer::disable)
                .build();
    }
}
