package com.harliton.refeicoes_api.security;
import java.security.*;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.stereotype.Component;
@Component
public class Senhas {
 private static final int ITERACOES=600000;
 private final SecureRandom random=new SecureRandom();
 public String criar(String senha) {
  byte[] sal=new byte[16]; random.nextBytes(sal);
  return "pbkdf2-sha256$"+ITERACOES+"$"+Base64.getEncoder().encodeToString(sal)+"$"+Base64.getEncoder().encodeToString(derivar(senha,sal,ITERACOES));
 }
 public boolean conferir(String senha,String hash) {
  try {
   String[] partes=hash.split("\\$");
   if(partes.length!=4||!partes[0].equals("pbkdf2-sha256")) return false;
   int iteracoes=Integer.parseInt(partes[1]);
   if(iteracoes<600000||iteracoes>2000000) return false;
   return MessageDigest.isEqual(Base64.getDecoder().decode(partes[3]),derivar(senha,Base64.getDecoder().decode(partes[2]),iteracoes));
  } catch(RuntimeException ex) { return false; }
 }
 private byte[] derivar(String senha,byte[] sal,int iteracoes) {
  var spec=new PBEKeySpec(senha.toCharArray(),sal,iteracoes,256);
  try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
  catch(GeneralSecurityException ex) { throw new IllegalStateException(ex); }
  finally { spec.clearPassword(); }
 }
}
