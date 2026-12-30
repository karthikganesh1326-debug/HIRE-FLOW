package com.hrinterviewsystem.security;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class JwtServiceTest {
 @Test void tokenRetainsLegacyUserClaims(){var service=new JwtService("short-key",86400000,new com.fasterxml.jackson.databind.ObjectMapper());String token=service.create("0123456789abcdef01234567","person@example.com","Person");var claims=service.parse(token);assertEquals("0123456789abcdef01234567",claims.get("userId",String.class));assertEquals("person@example.com",claims.get("email",String.class));assertEquals("Person",claims.get("name",String.class));assertNotNull(claims.getExpiration());}
 @Test void rejectsTamperedSignature(){var service=new JwtService("short-key",86400000,new com.fasterxml.jackson.databind.ObjectMapper());String token=service.create("0123456789abcdef01234567","person@example.com","Person");String[]parts=token.split("\\.");parts[2]=(parts[2].charAt(0)=='A'?"B":"A")+parts[2].substring(1);assertThrows(IllegalArgumentException.class,()->service.parse(String.join(".",parts)));}
 @Test void rejectsExpiredToken(){var service=new JwtService("short-key",0,new com.fasterxml.jackson.databind.ObjectMapper());String token=service.create("0123456789abcdef01234567","person@example.com","Person");assertThrows(IllegalArgumentException.class,()->service.parse(token));}
}
