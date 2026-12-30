package com.hrinterviewsystem.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Optional;
import java.lang.reflect.Proxy;
import com.hrinterviewsystem.controller.AuthController;
import com.hrinterviewsystem.controller.CandidateController;
import com.hrinterviewsystem.controller.InterviewController;
import com.hrinterviewsystem.controller.AssignedInterviewerController;
import com.hrinterviewsystem.controller.SectionController;
import com.hrinterviewsystem.entity.User;
import com.hrinterviewsystem.repository.CandidateRepository;
import com.hrinterviewsystem.repository.InterviewRepository;
import com.hrinterviewsystem.repository.AssignedInterviewerRepository;
import com.hrinterviewsystem.repository.SectionRepository;
import com.hrinterviewsystem.repository.InterviewQuestionRepository;
import com.hrinterviewsystem.repository.NotificationRepository;
import com.hrinterviewsystem.repository.UserRepository;
import com.hrinterviewsystem.service.ApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.MapPropertySource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.web.filter.CorsFilter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityConfigMockMvcTest {
 @Test void notificationPreflightUsesTheActiveSpringSecurityChain() throws Exception {
  try (var context = createContext()) {
   var filters=context.getBean(FilterChainProxy.class).getFilters("/api/notifications");
   org.junit.jupiter.api.Assertions.assertTrue(filters.stream().anyMatch(CorsFilter.class::isInstance),
    ()->"Active chain filters: "+filters.stream().map(f->f.getClass().getName()).toList());
   mvc(context).perform(options("/api/notifications?limit=50")
     .header("Origin", "http://localhost:5173")
     .header("Access-Control-Request-Method", "GET")
    .header("Access-Control-Request-Headers", "authorization,content-type"))
    .andExpect(status().isOk())
    .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
    .andExpect(header().string("Access-Control-Allow-Methods", org.hamcrest.Matchers.containsString("GET")))
    .andExpect(header().string("Access-Control-Allow-Headers", org.hamcrest.Matchers.containsStringIgnoringCase("authorization")))
    .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
  }
 }

 @Test void protectedGetStillRequiresJwtAndKeepsCorsHeaders() throws Exception {
  try (var context = createContext()) {
   for(String path:java.util.List.of("/api/candidates","/api/interviews","/api/assigned-interviewers","/api/sections")){
    mvc(context).perform(get(path).header("Origin", "http://localhost:5173"))
     .andExpect(status().isUnauthorized())
     .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    mvc(context).perform(get(path).header("Authorization", "Bearer not-a-valid-token"))
     .andExpect(status().isUnauthorized());
   }
  }
 }

 @Test void signinTokenAuthenticatesAllExpressProtectedRouteGroups() throws Exception {
  try (var context = createContext()) {
   var result=mvc(context).perform(post("/api/auth/signin")
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"email\":\"user@example.com\",\"password\":\"correct-password\"}"))
    .andExpect(status().isOk())
    .andExpect(jsonPath("$.message").value("Signin successful"))
    .andExpect(jsonPath("$.user.name").value("Test User"))
    .andExpect(jsonPath("$.user.email").value("user@example.com"))
    .andExpect(jsonPath("$.user.avatar").value(""))
    .andExpect(jsonPath("$.token").isNotEmpty())
    .andReturn();
   String token=new ObjectMapper().readTree(result.getResponse().getContentAsString()).get("token").asText();
   var claims=context.getBean(JwtService.class).parse(token);
   org.junit.jupiter.api.Assertions.assertEquals("0123456789abcdef01234567",claims.get("userId",String.class));
   for(String path:java.util.List.of("/api/candidates","/api/interviews","/api/assigned-interviewers","/api/sections")){
    mvc(context).perform(get(path).header("Authorization","Bearer "+token))
     .andExpect(status().isOk())
     .andExpect(content().json("[]"));
   }
  }
 }

 private static AnnotationConfigWebApplicationContext createContext() {
  var context = new AnnotationConfigWebApplicationContext();
  context.setServletContext(new MockServletContext());
  context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("cors-test", Map.of(
   "app.cors.origins", "http://localhost:5174",
   "app.jwt.secret", "mockmvc-test-secret",
   "app.jwt.expiration-ms", "3600000"
  )));
  context.register(TestApplication.class);
  context.refresh();
  return context;
 }

 private static MockMvc mvc(AnnotationConfigWebApplicationContext context) {
  return MockMvcBuilders.webAppContextSetup(context)
   .addFilters(context.getBean(FilterChainProxy.class))
   .build();
 }

 @Configuration(proxyBeanMethods = false)
 @EnableWebMvc
 @EnableWebSecurity
 @Import({SecurityConfig.class, TestBeans.class, CandidateController.class, InterviewController.class, AssignedInterviewerController.class, SectionController.class})
 static class TestApplication {}

 @Configuration(proxyBeanMethods = false)
 static class TestBeans {
  @Bean JwtService jwtService() {
   return new JwtService("mockmvc-test-secret", 3600000, new ObjectMapper());
  }
  @Bean UserRepository userRepository(PasswordEncoder encoder) {
   User user=new User();user.id="0123456789abcdef01234567";user.name="Test User";user.email="user@example.com";user.password=encoder.encode("correct-password");user.avatar="";
   return repository(UserRepository.class,(method,args)->switch(method.getName()){
    case "findByEmail","findById" -> Optional.of(user);
    case "existsByEmail" -> false;
    default -> defaultRepositoryResult(method);
   });
  }
  @Bean AuthController authController(UserRepository users,PasswordEncoder encoder,JwtService jwt) {
   return new AuthController(users,encoder,jwt,null);
  }
  @Bean CandidateRepository candidateRepository(){return ownerListRepository(CandidateRepository.class);}
  @Bean InterviewRepository interviewRepository(){return ownerListRepository(InterviewRepository.class);}
  @Bean AssignedInterviewerRepository assignedInterviewerRepository(){return ownerListRepository(AssignedInterviewerRepository.class);}
  @Bean SectionRepository sectionRepository(){return ownerListRepository(SectionRepository.class);}
  @Bean InterviewQuestionRepository interviewQuestionRepository(){return repository(InterviewQuestionRepository.class,(method,args)->defaultRepositoryResult(method));}
  @Bean NotificationRepository notificationRepository(){return repository(NotificationRepository.class,(method,args)->defaultRepositoryResult(method));}
  @Bean ApplicationService applicationService(UserRepository users,CandidateRepository candidates,InterviewRepository interviews,AssignedInterviewerRepository interviewers,SectionRepository sections,InterviewQuestionRepository questions,NotificationRepository notifications){return new ApplicationService(users,candidates,interviews,interviewers,sections,questions,notifications,new ObjectMapper());}
  private static <T>T ownerListRepository(Class<T>type){return repository(type,(method,args)->{
   if(method.getName().startsWith("findByUserId")){
    assertEquals("0123456789abcdef01234567",args[0]);
    var authentication=SecurityContextHolder.getContext().getAuthentication();
    assertEquals("0123456789abcdef01234567",authentication.getPrincipal());
    assertTrue(authentication.getAuthorities().stream().anyMatch(authority->authority.getAuthority().equals("ROLE_USER")));
   }
   return defaultRepositoryResult(method);
  });}
  private static <T>T repository(Class<T>type,java.util.function.BiFunction<java.lang.reflect.Method,Object[],Object> result){
   return type.cast(Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(proxy,method,args)->{
    if(method.getDeclaringClass()==Object.class)return switch(method.getName()){case "toString"->"test-"+type.getSimpleName();case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->null;};
    return result.apply(method,args);
   }));
  }
  private static Object defaultRepositoryResult(java.lang.reflect.Method method){
   if(Optional.class.isAssignableFrom(method.getReturnType()))return Optional.empty();
   if(java.util.List.class.isAssignableFrom(method.getReturnType()))return java.util.List.of();
   if(method.getReturnType()==boolean.class||method.getReturnType()==Boolean.class)return false;
   return null;
  }
 }

}
