package com.harliton.refeicoes_api.service;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import com.harliton.refeicoes_api.model.SessaoUsuario;
import com.harliton.refeicoes_api.repository.*;

class DispositivoPushServiceTest {
    private final List<List<Object>> operacoes = new ArrayList<>();
    private final SessaoUsuario sessao = new SessaoUsuario();
    private final String bearer = "sessao-teste";
    private final DispositivoPushRepository dispositivos = (DispositivoPushRepository) Proxy.newProxyInstance(
        getClass().getClassLoader(), new Class<?>[]{DispositivoPushRepository.class}, (p,m,a) -> {
            operacoes.add(Arrays.asList(m.getName(), a)); return null;
        });
    private final SessaoUsuarioRepository sessoes = (SessaoUsuarioRepository) Proxy.newProxyInstance(
        getClass().getClassLoader(), new Class<?>[]{SessaoUsuarioRepository.class}, (p,m,a) -> {
            assertEquals("bloquearPorHash", m.getName());
            assertEquals(AuthService.hash(bearer), a[0]);
            return Optional.of(sessao);
        });
    private final DispositivoPushService service = new DispositivoPushService(dispositivos, sessoes);
    DispositivoPushServiceTest() { sessao.setUsuarioId(2L); sessao.setExpiraEm(Instant.now().plusSeconds(3600)); }

    @Test void registraTokenNaSessaoAutenticadaERemoveTokenAnterior() {
        service.registrar(2L, bearer, "fcm:token", "FID");
        assertEquals("removerAnteriores", operacoes.get(0).get(0));
        assertEquals("registrar", operacoes.get(1).get(0));
        Object[] dados = (Object[]) operacoes.get(1).get(1);
        assertEquals(2L, dados[0]);
        assertEquals(AuthService.hash(bearer), dados[1]);
        assertEquals(AuthService.hash("fcm:token"), dados[2]);
        assertEquals("fcm:token", dados[3]);
        assertEquals("FID", dados[4]);
    }

    @Test void sessaoExpiradaOuDeOutraContaNaoRegistra() {
        assertThrows(ResponseStatusException.class, () -> service.registrar(3L, bearer, "fcm", null));
        sessao.setExpiraEm(Instant.now().minusSeconds(1));
        assertThrows(ResponseStatusException.class, () -> service.registrar(2L, bearer, "fcm", null));
        assertTrue(operacoes.isEmpty());
    }

    @Test void remocaoEstaLimitadaAContaESessaoAtuais() {
        service.remover(2L, bearer);
        assertEquals("remover", operacoes.get(0).get(0));
        assertArrayEquals(new Object[]{2L, AuthService.hash(bearer)}, (Object[]) operacoes.get(0).get(1));
    }
}
