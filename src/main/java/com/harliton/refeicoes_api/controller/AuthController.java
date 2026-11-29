package com.harliton.refeicoes_api.controller;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import com.harliton.refeicoes_api.dto.AuthDTO;
import com.harliton.refeicoes_api.security.UsuarioAtual;
import com.harliton.refeicoes_api.service.AuthService;
import lombok.RequiredArgsConstructor;
@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AuthController {
 private final AuthService auth;
 private final UsuarioAtual usuario;
 @io.swagger.v3.oas.annotations.security.SecurityRequirements
 @PostMapping("/cadastrar") @ResponseStatus(HttpStatus.CREATED) public AuthDTO.Sessao cadastrar(@Valid @RequestBody AuthDTO.Cadastro dto) {return auth.cadastrar(dto);}
 @io.swagger.v3.oas.annotations.security.SecurityRequirements
 @PostMapping("/entrar") public AuthDTO.Sessao entrar(@Valid @RequestBody AuthDTO.Login dto) {return auth.entrar(dto);}
 @GetMapping("/me") public AuthDTO.Conta conta() {return auth.conta(usuario.id());}
 @PutMapping("/me") public AuthDTO.Conta editar(@Valid @RequestBody AuthDTO.Perfil dto) {return auth.editarPerfil(usuario.id(),dto);}
 @PostMapping("/sair") @ResponseStatus(HttpStatus.NO_CONTENT) public void sair(HttpServletRequest request) {auth.sair(request.getHeader("Authorization").substring(7));}
}
