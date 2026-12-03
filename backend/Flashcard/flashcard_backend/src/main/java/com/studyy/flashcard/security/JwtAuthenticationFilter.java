package com.studyy.flashcard.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final AuthSessionValidator authSessionValidator;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            AuthSessionValidator authSessionValidator
    ) {
        this.jwtService = jwtService;
        this.authSessionValidator = authSessionValidator;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String header =
                request.getHeader("Authorization");

        if (header == null ||
                !header.startsWith("Bearer ")) {

            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }

        String token =
                header.substring(7);

        try {

            Long userId =
                    jwtService.extractUserId(token);

            boolean sessionActive =
                    authSessionValidator
                            .isSessionActive(token);

            if (!sessionActive) {

                SecurityContextHolder
                        .clearContext();

                writeUnauthorized(response);

                return;
            }

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userId.toString(),
                            null,
                            List.of()
                    );

            SecurityContextHolder
                    .getContext()
                    .setAuthentication(authentication);

        } catch (IllegalStateException ex) {

            SecurityContextHolder
                    .clearContext();

            response.setStatus(
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE
            );

            response.setContentType(
                    "application/json;charset=UTF-8"
            );

            response.getWriter().write(
                    """
                    {
                        "success": false,
                        "message": "Authentication Service tạm thời không khả dụng",
                        "data": null
                    }
                    """
            );

            return;

        } catch (Exception ex) {

            SecurityContextHolder
                    .clearContext();

            writeUnauthorized(response);

            return;
        }

        filterChain.doFilter(
                request,
                response
        );
    }

    private void writeUnauthorized(
            HttpServletResponse response
    ) throws IOException {

        response.setStatus(
                HttpServletResponse.SC_UNAUTHORIZED
        );

        response.setContentType(
                "application/json;charset=UTF-8"
        );

        response.getWriter().write(
                """
                {
                    "success": false,
                    "message": "Access Token không hợp lệ hoặc phiên đăng nhập đã hết hiệu lực",
                    "data": null
                }
                """
        );
    }
}