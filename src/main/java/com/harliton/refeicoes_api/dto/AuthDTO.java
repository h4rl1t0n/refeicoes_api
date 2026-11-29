package com.harliton.refeicoes_api.dto;
import jakarta.validation.constraints.*;
import java.time.Instant;
public final class AuthDTO {
 public record Cadastro(@NotBlank @Size(max=100) String nome, @NotBlank @Email @Size(max=254) String email, @NotBlank @Size(min=10,max=128) String senha) {}
 public record Perfil(@NotBlank @Size(max=100) String nome, @Size(max=2048) @Pattern(regexp="(?i)^https?://[^\\s/]+(?:/[^\\s]*)?$",message="Informe uma URL de foto valida") String fotoUrl) {}
 public record Login(@NotBlank @Email @Size(max=254) String email, @NotBlank @Size(max=128) String senha) {}
 public record Conta(Long id,String nome,String email,String fotoUrl) {}
 public record Sessao(String token,Instant expiraEm,Conta usuario) {}
}
