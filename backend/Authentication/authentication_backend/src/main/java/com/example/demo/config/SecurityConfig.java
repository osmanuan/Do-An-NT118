package com.example.demo.config;

import com.example.demo.repository.AuthSessionRepository;
import com.example.demo.service.JwtService;
import com.example.demo.security.AdminJwtAuthenticationFilter;
import com.example.demo.security.JwtAuthenticationFilter;

import org.springframework.core.annotation.Order;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;


import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // ==================================================================
    // 0. Xu ly /error
    //
    //    Khi mot request nem loi khong luong truoc duoc, container
    //    chuyen sang /error. Neu /error bi chan, client nhan 401
    //    "Chua duoc xac thuc" thay vi loi that -> cuc kho debug.
    //    Chuoi nay cho phep /error va khong dung session.
    // ==================================================================
    @Bean
    @Order(0)
    public SecurityFilterChain errorSecurityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
                .securityMatcher("/error")

                .csrf(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)

                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());

        return http.build();
    }

    // ==================================================================
    // 1. Chuoi rieng cho trang quan tri (/api/v1/admin/** + /admin/**)
    //
    //    Dung token "admin" (8 gio) thay cho session nguoi dung, va
    //    khong dung chung SecurityContext voi API nguoi dung.
    // ==================================================================
    @Bean
    @Order(1)
    public SecurityFilterChain adminSecurityFilterChain(
            HttpSecurity http,
            JwtService jwtService
    ) throws Exception {

        http
                .securityMatcher(
                        "/api/v1/admin/**",
                        "/admin/**",
                        "/admin",
                        "/favicon.ico",
                        "/",
                        "/index.html"
                )

                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)

                .authorizeHttpRequests(auth -> auth

                        // Dang nhap quan tri
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/admin/auth/login"
                        ).permitAll()

                        // Giao dien tinh: ai cung tai duoc, du lieu
                        // van phai qua API co token.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/admin/**",
                                "/admin",
                                "/",
                                "/index.html",
                                "/favicon.ico"
                        ).permitAll()

                        .anyRequest().hasRole("ADMIN")
                )

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                (request, response, authException) ->
                                        writeJson(
                                                response,
                                                HttpServletResponse
                                                        .SC_UNAUTHORIZED,
                                                "Phiên quản trị không hợp lệ hoặc đã hết hạn"
                                        )
                        )

                        .accessDeniedHandler(
                                (request, response, deniedException) ->
                                        writeJson(
                                                response,
                                                HttpServletResponse
                                                        .SC_FORBIDDEN,
                                                "Bạn không có quyền truy cập"
                                        )
                        )
                )

                .addFilterBefore(
                        new AdminJwtAuthenticationFilter(jwtService),
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    // ==================================================================
    // 2. Chuoi cho API nguoi dung (app Android)
    // ==================================================================
    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtService jwtService,
            AuthSessionRepository authSessionRepository
    ) throws Exception {

        http
                // Tắt CSRF cho REST API sử dụng Bearer Token
                .csrf(AbstractHttpConfigurer::disable)

                // Không sử dụng HTTP Session để lưu đăng nhập
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // Tắt form đăng nhập mặc định
                .formLogin(AbstractHttpConfigurer::disable)

                // Tắt HTTP Basic Authentication
                .httpBasic(AbstractHttpConfigurer::disable)

                // Phân quyền truy cập API
                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh",
                                "/api/v1/auth/logout",
                                "/api/v1/auth/totp/setup",
                                "/api/v1/auth/totp/confirm",
                                "/api/v1/auth/password/forgot",
                                "/api/v1/auth/password/reset",
                                "/api/v1/auth/oauth/google",
                                "/api/v1/auth/oauth/google/phone",
                                "/api/v1/auth/oauth/google/phone/resume",
                                "/api/v1/auth/oauth/google/phone/confirm",
                                "/api/v1/auth/passkeys/login/options",
                                "/api/v1/auth/passkeys/login/finish"
                        ).permitAll()

                        // Thong tin suc khoe don gian (khong lo du lieu)
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/health"
                        ).permitAll()

                        // Android doc file nay de xac nhan app duoc phep
                        // dung ma khoa (passkey) cua domain.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/.well-known/assetlinks.json"
                        ).permitAll()

                        // Tim kiem va xem bai kiem tra cong khai (Test Service).
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/public/tests",
                                "/api/v1/public/tests/**"
                        ).permitAll()

                        // Proxy sang Test Service: quan ly de va lich su lam bai can token.
                        .requestMatchers(
                                "/api/v1/tests",
                                "/api/v1/tests/**",
                                "/api/v1/attempts",
                                "/api/v1/attempts/**"
                        ).authenticated()

                        // Proxy sang Study Service. Van phai xac thuc: Study
                        // Service tu kiem tra lai token qua /auth/me, nhung
                        // chan o day som hon va tra 401 dung dinh dang.
                        //
                        // Chi can khai bao o day, khong can them vao
                        // JwtAuthenticationFilter.shouldNotFilter vi day la
                        // endpoint CAN token.
                        .requestMatchers(
                                "/api/v1/study-sessions/**",
                                "/api/v1/study-goals/**",
                                "/api/v1/schedule-events/**",
                                "/api/v1/flashcards/**",
                                "/api/v1/meetings/**",
                                "/api/v1/groups/**"
                        ).authenticated()

                        // Cac endpoint khac phai duoc xac thuc
                        .anyRequest().authenticated()
                )

                //Xử lý khi chưa được xác thực
                .exceptionHandling(exception ->
                        exception.authenticationEntryPoint(
                                (request, response, authException) -> {

                                    response.setStatus(
                                            HttpServletResponse.SC_UNAUTHORIZED
                                    );

                                    response.setContentType(
                                            "application/json;charset=UTF-8"
                                    );

                                    response.getWriter().write(
                                            "{\"success\":false,"
                                                    + "\"message\":\"Chưa được xác thực\","
                                                    + "\"data\":null}"
                                    );
                                }
                        )
                );

        http.addFilterBefore(
                new JwtAuthenticationFilter(
                        jwtService,
                        authSessionRepository
                ),
                UsernamePasswordAuthenticationFilter.class
        );

        return http.build();
    }

    private static void writeJson(
            HttpServletResponse response,
            int status,
            String message
    ) throws java.io.IOException {

        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");

        response.getWriter().write(
                "{\"success\":false,\"message\":\""
                        + message
                        + "\",\"data\":null}"
        );
    }
}
