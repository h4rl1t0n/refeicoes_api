package com.harliton.refeicoes_api.push;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import com.google.api.client.json.gson.GsonFactory;

class FirebasePushSenderTest {
    @Test void payloadEAndroidContemDestinoEConversaSemConfigurarIos() throws Exception {
        var evento = new PushMensagemEvento(2L, 3L, 4L, "Maria", "Receita compartilhada");
        String json = GsonFactory.getDefaultInstance().toString(FirebasePushSender.mensagem("fid-teste", "FID", evento));
        var payload = GsonFactory.getDefaultInstance().fromString(json, Map.class);
        assertEquals("fid-teste", payload.get("fid"));
        assertFalse(payload.containsKey("token"));
        var data = (Map<?,?>)payload.get("data");
        assertEquals("2", data.get("usuarioId"));
        assertEquals("3", data.get("conversaId"));
        assertEquals("4", data.get("mensagemId"));
        assertEquals("mensagem", data.get("tipo"));
        var android = (Map<?,?>)payload.get("android");
        var notificacao = (Map<?,?>)android.get("notification");
        assertEquals("mensagens", notificacao.get("channel_id"));
        assertEquals("ic_notificacao", notificacao.get("icon"));
        assertFalse(payload.containsKey("apns"));
        assertFalse(payload.containsKey("webpush"));
    }

    @Test void instalacoesAntigasContinuamRecebendoPorToken() throws Exception {
        var evento = new PushMensagemEvento(2L, 3L, 4L, "Maria", "Oi");
        String json = GsonFactory.getDefaultInstance().toString(FirebasePushSender.mensagem("token-antigo", "TOKEN", evento));
        var payload = GsonFactory.getDefaultInstance().fromString(json, Map.class);
        assertEquals("token-antigo", payload.get("token"));
        assertFalse(payload.containsKey("fid"));
    }
}
