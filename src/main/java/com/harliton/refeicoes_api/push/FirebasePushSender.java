package com.harliton.refeicoes_api.push;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import com.google.firebase.messaging.*;

@Component
public class FirebasePushSender implements PushSender {
    private static final Logger log = LoggerFactory.getLogger(FirebasePushSender.class);
    private final ObjectProvider<FirebaseMessaging> messaging;
    public FirebasePushSender(ObjectProvider<FirebaseMessaging> messaging) { this.messaging = messaging; }
    @Override public boolean habilitado() { return messaging.getIfAvailable() != null; }

    @SuppressWarnings("deprecation") // Compatibilidade com instalações que ainda usam tokens FCM.
    static Message mensagem(String token, String tipoAlvo, PushMensagemEvento evento) {
        var builder = Message.builder();
        if ("FID".equals(tipoAlvo)) builder.setFid(token); else builder.setToken(token);
        return builder
            .setNotification(Notification.builder().setTitle(evento.titulo()).setBody(evento.corpo()).build())
            .putData("tipo", "mensagem")
            .putData("conversaId", evento.conversaId().toString())
            .putData("mensagemId", evento.mensagemId().toString())
            .putData("usuarioId", evento.destinatarioId().toString())
            .setAndroidConfig(AndroidConfig.builder().setPriority(AndroidConfig.Priority.HIGH)
                .setTtl(3600000L)
                .setNotification(AndroidNotification.builder().setChannelId("mensagens")
                    .setIcon("ic_notificacao").setSound("default")
                    .setTag("conversa-" + evento.conversaId()).build()).build())
            .build();
    }

    @Override public Resultado enviar(String token, String tipoAlvo, PushMensagemEvento evento) {
        var firebase = messaging.getIfAvailable();
        if (firebase == null) return Resultado.FALHA;
        try {
            firebase.send(mensagem(token, tipoAlvo, evento));
            return Resultado.ENVIADO;
        } catch (FirebaseMessagingException ex) {
            if (ex.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) return Resultado.INVALIDO;
            // Não registrar tokens, credenciais nem o conteúdo das mensagens.
            log.warn("FCM falhou para mensagem {}: {}", evento.mensagemId(), ex.getMessagingErrorCode());
            return Resultado.FALHA;
        }
    }
}
