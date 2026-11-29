package com.harliton.refeicoes_api.service;

import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.harliton.refeicoes_api.repository.*;
import lombok.RequiredArgsConstructor;

@Service @Transactional @RequiredArgsConstructor
public class DispositivoPushService {
    private final DispositivoPushRepository dispositivos;
    private final SessaoUsuarioRepository sessoes;

    public void registrar(Long usuario, String sessaoToken, String token, String tipoAlvo) {
        String sessao = AuthService.hash(sessaoToken);
        sessoes.bloquearPorHash(sessao).filter(s -> s.getUsuarioId().equals(usuario)
            && s.getExpiraEm().isAfter(Instant.now())).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessao expirada. Entre novamente."));
        String hash = AuthService.hash(token);
        dispositivos.removerAnteriores(sessao, hash);
        dispositivos.registrar(usuario, sessao, hash, token, tipoAlvo == null ? "TOKEN" : tipoAlvo, Instant.now());
    }

    public void remover(Long usuario, String sessaoToken) {
        dispositivos.remover(usuario, AuthService.hash(sessaoToken));
    }
}
