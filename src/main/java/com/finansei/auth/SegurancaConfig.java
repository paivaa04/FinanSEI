package com.finansei.auth;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
class SegurancaConfig {

    private static final String[] ROTAS_PUBLICAS = {
        "/auth/**", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"
    };

    /** Os erros da segurança passam pelo TratadorDeErros, para saírem no mesmo formato dos demais. */
    private final HandlerExceptionResolver erros;

    SegurancaConfig(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver erros) {
        this.erros = erros;
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        return http
                // A API não usa cookies nem sessão, então não há o que proteger contra CSRF
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rotas -> rotas
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(ROTAS_PUBLICAS).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(servidor -> servidor
                        .jwt(jwt -> { })
                        .authenticationEntryPoint((req, res, e) -> erros.resolveException(req, res, null, e))
                        .accessDeniedHandler((req, res, e) -> erros.resolveException(req, res, null, e)))
                .build();
    }

    @Bean
    RequestRejectedHandler urlRejeitada() {
        return (req, res, e) -> erros.resolveException(req, res, null, e);
    }

    @Bean
    PasswordEncoder codificadorDeSenhas() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    JwtEncoder codificadorDeTokens(JwtProperties config) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(config.chave()));
    }

    @Bean
    JwtDecoder leitorDeTokens(JwtProperties config) {
        var leitor = NimbusJwtDecoder.withSecretKey(config.chave()).macAlgorithm(MacAlgorithm.HS256).build();
        leitor.setJwtValidator(JwtValidators.createDefaultWithIssuer(JwtProperties.EMISSOR));
        return leitor;
    }
}
