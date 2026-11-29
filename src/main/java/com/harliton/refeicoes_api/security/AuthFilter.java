package com.harliton.refeicoes_api.security;
import java.io.IOException;
import java.util.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;
import com.harliton.refeicoes_api.service.AuthService;
import lombok.RequiredArgsConstructor;
@Component @RequiredArgsConstructor
public class AuthFilter extends OncePerRequestFilter {
 private final AuthService auth;
 private final Map<String,long[]> tentativas=new HashMap<>();
 @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
  String path=request.getServletPath();
  if(path==null||path.isEmpty()) path=request.getRequestURI().substring(request.getContextPath().length());
  if(request.getMethod().equals("OPTIONS")||!(path.equals("/api")||path.startsWith("/api/"))) {chain.doFilter(request,response);return;}
  if(request.getMethod().equals("POST")&&(path.equals("/api/auth/entrar")||path.equals("/api/auth/cadastrar"))) {
   if(!permitir(request.getRemoteAddr())) {erro(response,429,"Muitas tentativas. Aguarde um minuto.");return;}
   chain.doFilter(request,response);return;
  }
  if(request.getMethod().equals("GET")&&path.matches("/api/imagens/[a-f0-9-]{36}\\.jpg")) {chain.doFilter(request,response);return;}
  String header=request.getHeader("Authorization");
  try {
   if(header==null||!header.startsWith("Bearer ")) {erro(response,401,"Entre na sua conta para continuar.");return;}
   request.setAttribute("usuarioId",auth.autenticar(header.substring(7)));
  } catch(ResponseStatusException ex) {erro(response,401,"Sessao invalida ou expirada. Entre novamente.");return;}
  chain.doFilter(request,response);
 }
 private synchronized boolean permitir(String ip) {
  long agora=System.currentTimeMillis();
  tentativas.entrySet().removeIf(e->e.getValue()[0]<agora-60000);
  if(tentativas.size()>=10000&&!tentativas.containsKey(ip)) return false;
  long[] janela=tentativas.computeIfAbsent(ip,k->new long[]{agora,0});
  return ++janela[1]<=20;
 }
 private void erro(HttpServletResponse response,int status,String message) throws IOException {
  response.setStatus(status);response.setContentType("application/json;charset=UTF-8");response.getWriter().write("{\"message\":\""+message+"\"}");
 }
}
