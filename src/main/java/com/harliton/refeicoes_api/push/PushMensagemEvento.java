package com.harliton.refeicoes_api.push;

public record PushMensagemEvento(Long destinatarioId, Long conversaId, Long mensagemId, String titulo, String corpo) {}
