package com.harliton.refeicoes_api.push;

import java.time.Instant;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.*;
import com.harliton.refeicoes_api.repository.DispositivoPushRepository;
import com.harliton.refeicoes_api.repository.ChatConversaRepository;

@Component
public class ChatPushListener {
    private static final Logger log = LoggerFactory.getLogger(ChatPushListener.class);
    private final PushSender sender;
    private final DispositivoPushRepository dispositivos;
    private final Executor executor;
    private final ChatConversaRepository conversas;
    public ChatPushListener(PushSender sender, DispositivoPushRepository dispositivos,
        @Qualifier("pushExecutor") Executor executor, ChatConversaRepository conversas) {
        this.sender = sender; this.dispositivos = dispositivos; this.executor = executor;this.conversas=conversas;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publicar(PushMensagemEvento evento) {
        try {
            if(!conversas.permitePush(evento.conversaId(),evento.destinatarioId())) return;
            if (sender.habilitado()) executor.execute(() -> enviar(evento));
        } catch (RuntimeException ex) {
            log.warn("Nao foi possivel agendar push da mensagem {}", evento.mensagemId());
        }
    }

    private void enviar(PushMensagemEvento evento) {
        try {
            for (var dispositivo : dispositivos.ativos(evento.destinatarioId(), Instant.now())) {
                try {
                    // Revalida antes de cada envio, inclusive após uma troca de conta.
                    if (!conversas.permitePush(evento.conversaId(),evento.destinatarioId()) || !dispositivos.aindaAtivo(dispositivo.getId(), evento.destinatarioId(),
                        dispositivo.getAtualizadoEm(), Instant.now())) continue;
                    if (sender.enviar(dispositivo.getToken(), dispositivo.getTipoAlvo(), evento) == PushSender.Resultado.INVALIDO) {
                        dispositivos.removerInvalido(dispositivo.getId(), dispositivo.getAtualizadoEm());
                    }
                } catch (RuntimeException ex) {
                    log.warn("Push falhou para dispositivo {} e mensagem {}", dispositivo.getId(), evento.mensagemId());
                }
            }
        } catch (RuntimeException ex) {
            log.warn("Falha ao consultar dispositivos para mensagem {}", evento.mensagemId());
        }
    }
}
