package com.example.vprofile.jwttoken;

import java.io.IOException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String uri = request.getRequestURI();
        System.out.println("Filter hit for URI: " + uri);
        // Skip the filter for public routes like login and signup
        if (isPublicRoute(request)) {
            System.out.println("Skipping filter for public route: " + uri);
            filterChain.doFilter(request, response);
            return;
        }

        // Log the entire Authorization header for debugging
        String token = getJwtFromRequest(request);
        System.out.println("Received Authorization Header: " + request.getHeader("Authorization"));

        if (token != null) {
            System.out.println("Received token: " + token);

            if (!isValidJwtFormat(token) || !jwtUtil.validateToken(token)) {
                System.out.println("JWT invalid or expired for URI: " + uri);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Token expired or invalid.");
                return;
            }

            String email = jwtUtil.extractEmail(token);
            String name = jwtUtil.extractUsername(token);

            System.out.println("Extracted email: " + email);
            System.out.println("Extracted name: " + name);

            SecurityContextHolder.getContext()
                    .setAuthentication(new UsernamePasswordAuthenticationToken(email, null, null));
        } else {
            System.out.println("No token found in request.");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("Authorization token missing.");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isPublicRoute(HttpServletRequest request) {
        // Check if the request is for public routes like login, signup, or
        // reset-password
        String uri = request.getRequestURI();
        System.out.println("Requested URI: " + uri); // Log the URI for debugging
        // These are the public "teaser" lists on the marketing homepage;
        // POST/PUT/DELETE to the same paths still require a valid JWT below.
        if ("GET".equalsIgnoreCase(request.getMethod())
                && (uri.equals("/api/jobs") || uri.equals("/api/success-stories")
                        || uri.equals("/api/partners") || uri.equals("/api/workshops"))) {
            return true;
        }
        return uri.equals("/api/users/signup/user") || uri.equals("/api/login")
                || uri.equals("/api/refresh-token")
                || uri.equals("/api/users/check-Recruteremail")
                || uri.equals("/api/users/check-email") || uri.equals("api/users/check-phone")
                || uri.equals("/api/users/update-password")
                || uri.equals("/api/password/forgot") || uri.equals("/api/password/reset") || uri.equals("/api/auth/signup/placement")
                || uri.equals("/api/verify-email") || uri.equals("/api/verify/send") || uri.equals("/api/cohort/check") || uri.equals("/api/verify/placement/{token}")
                || uri.equals("/api/users/share") || uri.startsWith("/api/v/") || uri.equals("/api/videos/video/{videoId}")
                || uri.equals("/api/auth/linkedin");
    }

    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            String token = bearerToken.substring(7); // Remove "Bearer " prefix
            System.out.println("Extracted Token: " + token);
            return token;
        }
        return null;
    }

    private boolean isValidJwtFormat(String token) {
        return token != null && token.split("\\.").length == 3; // Valid JWT should have 3 parts
    }
}
