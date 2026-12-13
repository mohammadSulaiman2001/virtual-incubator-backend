package com.vis.incubator.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.common.security.CustomOAuth2UserService;
import com.vis.incubator.common.security.CustomUserDetailsService;
import com.vis.incubator.common.security.JwtAuthenticationFilter;
import com.vis.incubator.common.security.OAuth2AuthenticationSuccessHandler;
import com.vis.incubator.common.service.MessageService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.access.expression.method.DefaultMethodSecurityExpressionHandler;
import org.springframework.security.access.expression.method.MethodSecurityExpressionHandler;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.expression.DefaultWebSecurityExpressionHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.Optional;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final CustomUserDetailsService userDetailsService;
    private final CorsConfigurationSource corsConfigurationSource;
    private final ObjectMapper objectMapper;
    private final MessageService messageService;
    private final PasswordEncoder passwordEncoder;
    private final CustomOAuth2UserService customOAuth2UserService;
    private final OAuth2AuthenticationSuccessHandler oauth2SuccessHandler;
    private final Optional<ClientRegistrationRepository> clientRegistrationRepository;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthFilter,
                          CustomUserDetailsService userDetailsService,
                          CorsConfigurationSource corsConfigurationSource,
                          ObjectMapper objectMapper,
                          MessageService messageService,
                          PasswordEncoder passwordEncoder,
                          CustomOAuth2UserService customOAuth2UserService,
                          OAuth2AuthenticationSuccessHandler oauth2SuccessHandler,
                          Optional<ClientRegistrationRepository> clientRegistrationRepository) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.userDetailsService = userDetailsService;
        this.corsConfigurationSource = corsConfigurationSource;
        this.objectMapper = objectMapper;
        this.messageService = messageService;
        this.passwordEncoder = passwordEncoder;
        this.customOAuth2UserService = customOAuth2UserService;
        this.oauth2SuccessHandler = oauth2SuccessHandler;
        this.clientRegistrationRepository = clientRegistrationRepository;
    }

    @Bean
    public RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.withDefaultRolePrefix()
                .role("ADMIN").implies("MANAGER")
                .build();
    }

    @Bean
    public MethodSecurityExpressionHandler methodSecurityExpressionHandler(RoleHierarchy roleHierarchy) {
        DefaultMethodSecurityExpressionHandler expressionHandler = new DefaultMethodSecurityExpressionHandler();
        expressionHandler.setRoleHierarchy(roleHierarchy);
        return expressionHandler;
    }

    @Bean
    public DefaultWebSecurityExpressionHandler customWebSecurityExpressionHandler(RoleHierarchy roleHierarchy) {
        DefaultWebSecurityExpressionHandler expressionHandler = new DefaultWebSecurityExpressionHandler();
        expressionHandler.setRoleHierarchy(roleHierarchy);
        return expressionHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, RoleHierarchy roleHierarchy) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Public Auth Endpoints & OAuth2 callbacks
                        .requestMatchers("/api/v1/auth/**", "/api/auth/**").permitAll()
                        .requestMatchers("/api/v1/admin/auth/**", "/api/admin/auth/**").permitAll()
                        .requestMatchers("/oauth2/**", "/login/oauth2/**").permitAll()
                        // Public Common Utilities (Country Prefixes)
                        .requestMatchers("/api/v1/common/**", "/api/common/**").permitAll()
                        // Public File Access (Uploaded Photos, Pitch Decks, Documents, CMS Media)
                        .requestMatchers("/api/v1/files/**", "/api/files/**").permitAll()
                        .requestMatchers("/uploads/**").permitAll()
                        // Public CMS Home Page Layout (GET only)
                        .requestMatchers(HttpMethod.GET, "/api/v1/cms/home", "/api/cms/home").permitAll()
                        // Secured CMS Home Page Update & Image Uploads (MANAGER or ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/cms/home", "/api/cms/home").hasRole("MANAGER")
                        .requestMatchers("/api/v1/cms/upload", "/api/cms/upload").hasRole("MANAGER")
                        // Global Footer Endpoints
                        .requestMatchers(HttpMethod.GET, "/api/v1/cms/footer", "/api/cms/footer").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/v1/cms/footer", "/api/cms/footer").hasRole("MANAGER")
                        // CMS Static Support Pages (FAQ, Privacy Policy, Terms of Service)
                        .requestMatchers(HttpMethod.GET, "/api/v1/cms/pages/**", "/api/cms/pages/**").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/v1/cms/pages/**", "/api/cms/pages/**").hasRole("MANAGER")
                        // Contact Us Inquiries Endpoints
                        .requestMatchers(HttpMethod.POST, "/api/v1/cms/contact-messages", "/api/cms/contact-messages").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/cms/contact-messages", "/api/cms/contact-messages").hasRole("MANAGER")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/cms/contact-messages/**", "/api/cms/contact-messages/**").hasRole("MANAGER")
                        // Public Dynamic Form Schema (GET only)
                        .requestMatchers(HttpMethod.GET, "/api/v1/cms/forms/**").permitAll()
                        // CMS Form Configuration: ADMIN only (creates, updates, deletes, toggles)
                        .requestMatchers("/api/v1/cms/forms/**").hasRole("ADMIN")
                        // Management Endpoints: MANAGER or ADMIN (inherited via RoleHierarchy)
                        .requestMatchers("/api/v1/management/**", "/api/manager/**").hasRole("MANAGER")
                        // Venture Endpoints: VENTURE role only
                        .requestMatchers("/api/v1/venture/**", "/api/venture/**").hasRole("VENTURE")
                        // Internal H2 Console and Actuator if enabled
                        .requestMatchers("/h2-console/**", "/error").permitAll()
                        // Any other request must be authenticated
                        .requestMatchers(HttpMethod.GET, "/api/courses", "/api/courses/*",
                                "/api/v1/courses", "/api/v1/courses/*").permitAll()
                        .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(customAuthenticationEntryPoint())
                        .accessDeniedHandler(customAccessDeniedHandler())
                );

        if (clientRegistrationRepository.isPresent()) {
            http.oauth2Login(oauth2 -> oauth2
                    .userInfoEndpoint(userInfo -> userInfo.userService(customOAuth2UserService))
                    .successHandler(oauth2SuccessHandler)
            );
        }

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder);
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public AuthenticationEntryPoint customAuthenticationEntryPoint() {
        return (request, response, authException) -> {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            String message = messageService.getMessage("auth.unauthorized", request.getLocale());
            ApiResponse<Void> apiResponse = ApiResponse.error(message);
            response.getWriter().write(objectMapper.writeValueAsString(apiResponse));
        };
    }

    @Bean
    public AccessDeniedHandler customAccessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            String message = messageService.getMessage("auth.access_denied", request.getLocale());
            ApiResponse<Void> apiResponse = ApiResponse.error(message);
            response.getWriter().write(objectMapper.writeValueAsString(apiResponse));
        };
    }
}
