package com.harliton.refeicoes_api.security;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Component
public class UsuarioAtual {
 public Long id() {
  var attrs=RequestContextHolder.getRequestAttributes();
  if(attrs instanceof ServletRequestAttributes servlet && servlet.getRequest().getAttribute("usuarioId") instanceof Long id) return id;
  throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Entre na sua conta para continuar.");
 }
}
