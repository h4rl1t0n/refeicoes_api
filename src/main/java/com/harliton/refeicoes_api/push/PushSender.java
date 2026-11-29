package com.harliton.refeicoes_api.push;

public interface PushSender {
    enum Resultado { ENVIADO, INVALIDO, FALHA }
    boolean habilitado();
    Resultado enviar(String token, String tipoAlvo, PushMensagemEvento evento);
}
