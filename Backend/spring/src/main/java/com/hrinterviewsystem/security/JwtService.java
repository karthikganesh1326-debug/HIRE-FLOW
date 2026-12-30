package com.hrinterviewsystem.security;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

@Service public class JwtService {
 private static final Base64.Encoder ENC=Base64.getUrlEncoder().withoutPadding();
 private static final Base64.Decoder DEC=Base64.getUrlDecoder();
 private final byte[] key;private final long expiration;private final ObjectMapper mapper;
 public JwtService(@Value("${app.jwt.secret}")String secret,@Value("${app.jwt.expiration-ms}")long expiration,ObjectMapper mapper){if(secret==null||secret.isBlank())throw new IllegalArgumentException("JWT_SECRET must be configured");this.key=secret.getBytes(StandardCharsets.UTF_8);this.expiration=expiration;this.mapper=mapper;}
 public String create(String id,String email,String name){try{long issued=System.currentTimeMillis()/1000;Map<String,Object>header=Map.of("alg","HS256","typ","JWT");Map<String,Object>payload=new LinkedHashMap<>();payload.put("userId",id);payload.put("email",email);payload.put("name",name);payload.put("iat",issued);payload.put("exp",issued+expiration/1000);String unsigned=ENC.encodeToString(mapper.writeValueAsBytes(header))+"."+ENC.encodeToString(mapper.writeValueAsBytes(payload));return unsigned+"."+ENC.encodeToString(mac(unsigned));}catch(Exception e){throw new IllegalStateException("Could not create JWT",e);}}
 public TokenClaims parse(String token){try{String[]parts=token.split("\\.",-1);if(parts.length!=3)throw new IllegalArgumentException("Malformed JWT");Map<String,Object>header=mapper.readValue(DEC.decode(parts[0]),new TypeReference<>(){});if(!"HS256".equals(header.get("alg")))throw new IllegalArgumentException("Unsupported JWT algorithm");byte[]expected=mac(parts[0]+"."+parts[1]),received=DEC.decode(parts[2]);if(!MessageDigest.isEqual(expected,received))throw new IllegalArgumentException("Invalid JWT signature");Map<String,Object>payload=mapper.readValue(DEC.decode(parts[1]),new TypeReference<>(){});Object expiry=payload.get("exp");if(expiry instanceof Number n&&System.currentTimeMillis()/1000>=n.longValue())throw new IllegalArgumentException("JWT expired");return new TokenClaims(payload);}catch(Exception e){throw new IllegalArgumentException("Invalid token",e);}}
 private byte[]mac(String content)throws Exception{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(key,"HmacSHA256"));return mac.doFinal(content.getBytes(StandardCharsets.US_ASCII));}
 public static class TokenClaims extends LinkedHashMap<String,Object>{TokenClaims(Map<String,Object>values){super(values);}public <T>T get(String name,Class<T>type){Object value=super.get(name);return value==null?null:type.cast(value);}public Date getExpiration(){Object value=super.get("exp");return value instanceof Number n?new Date(n.longValue()*1000):null;}public String getSubject(){return (String)super.get("sub");}}
}
