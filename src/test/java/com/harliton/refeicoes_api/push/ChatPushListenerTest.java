package com.harliton.refeicoes_api.push;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.*;
import org.springframework.transaction.*;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.*;
import com.harliton.refeicoes_api.model.DispositivoPush;
import com.harliton.refeicoes_api.repository.DispositivoPushRepository;
import com.harliton.refeicoes_api.repository.ChatConversaRepository;

class ChatPushListenerTest {
    final List<DispositivoPush> lista = new ArrayList<>();
    final List<Long> removidos = new ArrayList<>();
    final List<String> enviados = new ArrayList<>();
    boolean habilitado = true, ativo = true, permitePush = true;
    final ChatConversaRepository conversas = (ChatConversaRepository) Proxy.newProxyInstance(getClass().getClassLoader(),new Class<?>[]{ChatConversaRepository.class},(p,m,a)->permitePush);
    PushSender.Resultado resultado = PushSender.Resultado.ENVIADO;
    final PushMensagemEvento evento = new PushMensagemEvento(2L, 3L, 4L, "Maria", "Oi");
    final PushSender sender = new PushSender() {
        public boolean habilitado() { return habilitado; }
        public Resultado enviar(String token, String tipoAlvo, PushMensagemEvento evento) {
            enviados.add(token);
            if (token.equals("falha")) throw new IllegalStateException();
            return resultado;
        }
    };
    final DispositivoPushRepository repo = (DispositivoPushRepository) Proxy.newProxyInstance(
        getClass().getClassLoader(), new Class<?>[]{DispositivoPushRepository.class}, (p,m,a) -> switch(m.getName()) {
            case "ativos" -> { assertEquals(2L, a[0]); yield lista; }
            case "aindaAtivo" -> ativo;
            case "removerInvalido" -> { removidos.add((Long)a[0]); assertEquals(lista.get(0).getAtualizadoEm(), a[1]); yield null; }
            default -> throw new UnsupportedOperationException(m.getName());
        });
    ChatPushListenerTest() { adicionar("token"); }
    void adicionar(String token) {
        var d = new DispositivoPush(); d.setId((long)lista.size()+1); d.setUsuarioId(2L);
        d.setToken(token); d.setAtualizadoEm(Instant.now()); lista.add(d);
    }
    ChatPushListener listener() { return new ChatPushListener(sender, repo, Runnable::run, conversas); }

    @Test void somenteDispositivosAtivosDoDestinatarioRecebem() {
        listener().publicar(evento); assertEquals(List.of("token"), enviados); assertTrue(removidos.isEmpty());
        ativo = false; listener().publicar(evento); assertEquals(1, enviados.size());
    }
    @Test void silenciadaNaoEnviaMesmoSeAvisoJaEstavaNaFila(){
        var fila=new ArrayList<Runnable>();
        var listener=new ChatPushListener(sender,repo,fila::add,conversas);
        listener.publicar(evento);assertEquals(1,fila.size());
        permitePush=false;fila.get(0).run();assertTrue(enviados.isEmpty());
        listener.publicar(evento);assertEquals(1,fila.size());
    }
    @Test void tokenInvalidoERemovidoSemRemoverDemaisDispositivos() {
        resultado = PushSender.Resultado.INVALIDO;
        listener().publicar(evento); assertEquals(List.of(1L), removidos);
    }
    @Test void falhaTransitoriaNaoRemoveTokenENaoImpedeDemaisEnvios() {
        lista.clear(); adicionar("falha"); adicionar("outro");
        resultado = PushSender.Resultado.FALHA;
        assertDoesNotThrow(() -> listener().publicar(evento));
        assertEquals(List.of("falha", "outro"), enviados); assertTrue(removidos.isEmpty());
    }
    @Test void filaCheiaEFirebaseDesabilitadoNaoAfetamChat() {
        var listener = new ChatPushListener(sender, repo, tarefa -> { throw new RejectedExecutionException(); }, conversas);
        assertDoesNotThrow(() -> listener.publicar(evento)); assertTrue(enviados.isEmpty());
        habilitado = false; listener().publicar(evento); assertTrue(enviados.isEmpty());
    }

    @Configuration @EnableTransactionManagement
    static class Config {}

    @Test void soEnviaDepoisDoCommitENuncaAposRollback() {
        var manager = new AbstractPlatformTransactionManager() {
            protected Object doGetTransaction() { return new Object(); }
            protected void doBegin(Object t, TransactionDefinition d) {}
            protected void doCommit(DefaultTransactionStatus s) {}
            protected void doRollback(DefaultTransactionStatus s) {}
        };
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(Config.class);
            context.registerBean(ChatPushListener.class, this::listener);
            context.refresh();
            var tx = new TransactionTemplate(manager);
            tx.executeWithoutResult(status -> {
                context.publishEvent(evento); assertTrue(enviados.isEmpty());
            });
            assertEquals(1, enviados.size());
            tx.executeWithoutResult(status -> {
                context.publishEvent(evento); status.setRollbackOnly();
            });
            assertEquals(1, enviados.size());
        }
    }
}
