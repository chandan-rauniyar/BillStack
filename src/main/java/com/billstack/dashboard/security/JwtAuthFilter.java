package com.billstack.dashboard.security;


import com.billstack.common.entity.BusinessUser;
import com.billstack.common.repository.BusinessUserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final DashboardUserDetailsService dashboardUserDetailsService;
    private final BusinessUserRepository userRepository;

    // Routes that are allowed even with incomplete onboarding
    // User must be able to submit onboarding form and logout
    private static final List<String> ONBOARDING_ALLOWED_ROUTES = List.of(
            "/auth/onboarding",
            "/auth/logout",
            "/auth/refresh-token",
            "/auth/me"
    );

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");

        // No token → skip JWT processing
        if(authHeader == null || !authHeader.startsWith("Bearer ")){
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);
        String email;

        try{
            email = jwtService.extractEmail(token);
        } catch (Exception e){
            //if token is invalid
            filterChain.doFilter(request, response);
            return;
        }


        if(email != null && SecurityContextHolder.getContext().getAuthentication() == null){

            UserDetails userDetails = dashboardUserDetailsService.loadUserByUsername(email);
            if(jwtService.isTokenValid(token)){
                // ── ONBOARDING CHECK ───────────────────

                // Load the actual user to check onboarding status
                BusinessUser user = userRepository.findByEmail(email).orElse(null);

                if(user != null && !user.getOnboardingCompleted()){
                    String requestPath = request.getRequestURI();
                    boolean isAllowed = ONBOARDING_ALLOWED_ROUTES
                            .stream()
                            .anyMatch(requestPath::startsWith);

                    if(!isAllowed) {
                        // Block access — onboarding not complete
                        // Return JSON response telling frontend
                        // to redirect to onboarding page

                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.setContentType("application/json");
                        response.getWriter().write("""
                                {
                                    "success": false,
                                    "onboardingRequired": true,
                                    "message": "Please complete your company profile to continue",
                                    "redirectTo": "/onboarding"
                                }
                                """);
                        return;
                    }
                }

                // Set authentication in security context
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );

                authToken.setDetails(
                        new WebAuthenticationDetailsSource()
                                .buildDetails(request)
                );

                SecurityContextHolder.getContext()
                        .setAuthentication(authToken);
            }
        }
        filterChain.doFilter(request, response);
    }
}
