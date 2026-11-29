package com.harliton.refeicoes_api.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.harliton.refeicoes_api.dto.DispositivoPushDTO;
import com.harliton.refeicoes_api.security.UsuarioAtual;
import com.harliton.refeicoes_api.service.DispositivoPushService;
import lombok.RequiredArgsConstructor;

@RestController @RequestMapping("/api/notificacoes/dispositivo") @RequiredArgsConstructor
public class DispositivoPushController {
    private final DispositivoPushService dispositivos;
    private final UsuarioAtual usuario;

    @PutMapping @ResponseStatus(HttpStatus.NO_CONTENT)
    public void registrar(@RequestHeader("Authorization") String auth, @Valid @RequestBody DispositivoPushDTO dto) {
        dispositivos.registrar(usuario.id(), auth.substring(7), dto.token(), dto.tipoAlvo());
    }

    @DeleteMapping @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@RequestHeader("Authorization") String auth) {
        dispositivos.remover(usuario.id(), auth.substring(7));
    }
}
