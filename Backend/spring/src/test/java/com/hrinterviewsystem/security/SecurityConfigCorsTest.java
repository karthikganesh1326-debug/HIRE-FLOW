package com.hrinterviewsystem.security;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.io.IOException;
import jakarta.servlet.ServletException;
import org.springframework.mock.web.MockHttpServletResponse;

class SecurityConfigCorsTest {
 @Test void allowsDevelopmentFrontendAndRequiredPreflightHeaders(){
  CorsConfigurationSource source=new SecurityConfig().cors("http://localhost:5174");
  var request=new MockHttpServletRequest("OPTIONS","/api/notifications");
  var config=source.getCorsConfiguration(request);

  assertNotNull(config);
  assertTrue(config.checkOrigin("http://localhost:5173")!=null);
  assertTrue(config.checkOrigin("http://localhost:5174")!=null);
  assertNull(config.checkOrigin("http://malicious.example"));
  assertTrue(config.getAllowedMethods().containsAll(
    List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS")));
  assertTrue(config.getAllowedHeaders().containsAll(
    List.of("Authorization","Content-Type","Accept","X-Requested-With")));
  assertTrue(config.getAllowCredentials());
 }

 @Test void preflightIsAnsweredForNotificationAndProtectedApiRoutes() throws ServletException, IOException {
  var source=new SecurityConfig().cors("");
  for(String path:List.of("/api/notifications","/api/candidates")){
   var request=new MockHttpServletRequest("OPTIONS",path);
   request.addHeader("Origin","http://localhost:5173");
   request.addHeader("Access-Control-Request-Method","GET");
   request.addHeader("Access-Control-Request-Headers","authorization,content-type");
   var response=new MockHttpServletResponse();
   var reachedSecurity=new boolean[]{false};
   FilterChain chain=(ServletRequest req,ServletResponse res)->reachedSecurity[0]=true;

   new CorsFilter(source).doFilter(request,response,chain);

   assertEquals(200,response.getStatus());
   assertEquals("http://localhost:5173",response.getHeader("Access-Control-Allow-Origin"));
   assertTrue(response.getHeader("Access-Control-Allow-Methods").contains("GET"));
   assertTrue(response.getHeader("Access-Control-Allow-Headers").toLowerCase().contains("authorization"));
   assertFalse(reachedSecurity[0],"Valid preflight should finish before authentication filters");
  }
 }
}
