package com.hrinterviewsystem.security;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean CorsConfigurationSource cors(@Value("${app.cors.origins:}") String origins){
  var allowedOrigins=new LinkedHashSet<String>();
  allowedOrigins.add("http://localhost:5173");
  Arrays.stream(origins.split(",")).map(String::trim).filter(origin->!origin.isEmpty()&&!origin.equals("*")).forEach(allowedOrigins::add);
  var c=new CorsConfiguration();
  c.setAllowedOrigins(new ArrayList<>(allowedOrigins));
  c.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
  c.setAllowedHeaders(List.of("Authorization","Content-Type","Accept","X-Requested-With"));
  c.setAllowCredentials(true);
  c.setMaxAge(3600L);
  var s=new UrlBasedCorsConfigurationSource();s.registerCorsConfiguration("/**",c);return s;
 }
 @Bean SecurityFilterChain chain(HttpSecurity http,JwtService jwt,@Qualifier("cors") CorsConfigurationSource corsConfigurationSource)throws Exception{
  http.csrf(x->x.disable()).cors(x->x.configurationSource(corsConfigurationSource)).sessionManagement(x->x.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .exceptionHandling(x->x.authenticationEntryPoint((r,s,e)->{s.setStatus(401);s.setContentType("application/json");boolean require=isRequireAuth(r);s.getWriter().write(require?"{\"error\":\"Authorization token required\"}":"{\"message\":\"No token provided\"}");}))
   .authorizeHttpRequests(x->x.requestMatchers(HttpMethod.OPTIONS,"/**").permitAll().requestMatchers("/","/api/auth/signin","/api/auth/signup","/api/interview-questions/**","/api/notifications/**").permitAll().anyRequest().authenticated())
   .addFilterBefore(new TokenFilter(jwt),UsernamePasswordAuthenticationFilter.class);
  return http.build();
 }
 private static boolean isRequireAuth(HttpServletRequest r){String p=r.getRequestURI();return p.startsWith("/api/candidates")||p.startsWith("/api/sections");}
 static class TokenFilter extends OncePerRequestFilter {
  private final JwtService jwt;TokenFilter(JwtService j){jwt=j;}
  @Override protected boolean shouldNotFilter(HttpServletRequest r){if("OPTIONS".equalsIgnoreCase(r.getMethod()))return true;String p=r.getRequestURI();return p.equals("/")||p.equals("/api/auth/signin")||p.equals("/api/auth/signup")||p.startsWith("/api/interview-questions/")||p.equals("/api/interview-questions")||p.startsWith("/api/notifications/")||p.equals("/api/notifications");}
  protected void doFilterInternal(HttpServletRequest r,HttpServletResponse s,FilterChain c)throws ServletException,IOException{
   String h=r.getHeader("Authorization");
   if(h!=null){boolean require=isRequireAuth(r);try{
    String raw=h.startsWith("Bearer ")?h.substring(7):h.split(" ").length>1?h.split(" ")[1]:"";
    var claims=jwt.parse(raw);String id=claims.get("userId",String.class);if(id==null)id=claims.get("id",String.class);if(id==null)id=claims.get("_id",String.class);if(id==null)id=claims.getSubject();
   if(id==null){s.setStatus(401);s.setContentType("application/json");s.getWriter().write(require?"{\"error\":\"Invalid token - no user ID\"}":"{\"message\":\"Invalid token\"}");return;}
    var auth=new UsernamePasswordAuthenticationToken(id,null,List.of(new SimpleGrantedAuthority("ROLE_USER")));auth.setDetails(claims);SecurityContextHolder.getContext().setAuthentication(auth);
   }catch(Exception ignored){s.setStatus(401);s.setContentType("application/json");s.getWriter().write(require?"{\"error\":\"Request not authorized\"}":"{\"message\":\"Invalid token\"}");return;}}
   c.doFilter(r,s);
  }
 }
}
