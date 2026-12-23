package com.cinenook.config;

import com.cinenook.service.TokenService;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.io.IOException;
import java.util.List;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
    @Bean CorsConfigurationSource corsConfigurationSource(){
        var cors=new CorsConfiguration();
        // Only the public CineNook frontend may read cross-origin API responses.
        cors.setAllowedOrigins(List.of("https://cinenook-live-demo.onrender.com"));
        cors.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));
        cors.setAllowedHeaders(List.of("Accept","Content-Type","Authorization"));
        cors.setAllowCredentials(false);
        cors.setMaxAge(3600L);
        var source=new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**",cors);
        return source;
    }
    @Bean SecurityFilterChain security(HttpSecurity http,TokenService tokens)throws Exception{
        // CSRF is disabled because no cookie authenticates API requests: explicit Bearer token only.
        return http.cors(c->c.configurationSource(corsConfigurationSource())).csrf(csrf->csrf.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a->a.requestMatchers("/","/index.html","/assets/**","/app.js","/styles.css","/favicon.ico","/error").permitAll()
                .requestMatchers("/api/auth/register","/api/auth/login","/api/movies","/api/movies/*/shows","/api/shows/*/seats","/api/theatres","/api/health").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN").anyRequest().authenticated())
            .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->json(res,401,"Please sign in to continue."))
                .accessDeniedHandler((req,res,ex)->json(res,403,"You do not have permission.")))
            .headers(h->h.contentSecurityPolicy(c->c.policyDirectives("default-src 'self'; img-src 'self' data:; style-src 'self'; script-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'")))
            .addFilterBefore(new BearerFilter(tokens),UsernamePasswordAuthenticationFilter.class).build();
    }
    static void json(HttpServletResponse res,int status,String message)throws IOException{
        res.setStatus(status);res.setContentType("application/json");res.getWriter().write("{\"message\":\""+message+"\"}");
    }
    public static String token(String header){return header!=null && header.startsWith("Bearer ")?header.substring(7):null;}
    private static class BearerFilter extends OncePerRequestFilter{
        final TokenService tokens;BearerFilter(TokenService t){tokens=t;}
        @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
            tokens.resolve(token(req.getHeader("Authorization"))).ifPresent(id->{
                var auth=new UsernamePasswordAuthenticationToken(id,null,List.of(new SimpleGrantedAuthority("ROLE_"+id.role())));
                SecurityContextHolder.getContext().setAuthentication(auth);
            });
            chain.doFilter(req,res);
        }
    }
}
