package com.harliton.refeicoes_api.dto;
import java.time.Instant;
import java.util.UUID;
import jakarta.validation.constraints.*;
public final class ChatDTO {
 public record Pessoa(Long id,String nome,String fotoUrl) {}
 public record ReceitaCartao(Long id,String titulo,String imagemUrl,boolean disponivel) {}
 public record Resposta(Long id,Long remetenteId,String resumo) {}
 public record Mensagem(Long id,Long conversaId,Long remetenteId,UUID clienteId,String tipo,String texto,ReceitaCartao receita,Instant criadaEm,String fotoUrl,Resposta resposta) {}
 public record Conversa(Long id,Pessoa pessoa,Mensagem ultimaMensagem,long naoLidas,long ultimaLidaPeloOutro,Instant atualizadoEm,boolean silenciada) {}
 public record Abrir(@NotNull @Positive Long usuarioId) {}
 public record Enviar(@NotNull UUID clienteId,@Size(max=4000) String texto,@Positive Long receitaId,@Positive Long respostaId) {
  public Enviar(UUID clienteId,String texto,Long receitaId){this(clienteId,texto,receitaId,null);}
 }
 public record Preferencias(@NotNull Boolean silenciada) {}
 public record Ler(@NotNull @Positive Long ultimaMensagemId) {}
 public record Total(long naoLidas) {}
}
