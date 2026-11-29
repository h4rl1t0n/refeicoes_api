package com.harliton.refeicoes_api.service;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.harliton.refeicoes_api.dto.AuthDTO;
import com.harliton.refeicoes_api.model.*;
import com.harliton.refeicoes_api.repository.*;
import com.harliton.refeicoes_api.security.Senhas;
import lombok.RequiredArgsConstructor;
@Service @Transactional @RequiredArgsConstructor
public class AuthService {
 private final UsuarioRepository usuarios;
 private final SessaoUsuarioRepository sessoes;
 private final Senhas senhas;
 private final SecureRandom random=new SecureRandom();
 private static final String DUMMY_HASH=new Senhas().criar("nao-e-uma-conta");
 private String normalizar(String email) { return email.trim().toLowerCase(Locale.ROOT); }
 public AuthDTO.Sessao cadastrar(AuthDTO.Cadastro dto) {
  String email=normalizar(dto.email());
  if(usuarios.existsByEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Este email ja esta cadastrado.");
  Usuario usuario=new Usuario(); usuario.setNome(dto.nome().trim()); usuario.setEmail(email); usuario.setSenhaHash(senhas.criar(dto.senha()));
  return iniciar(usuarios.saveAndFlush(usuario));
 }
 public AuthDTO.Sessao entrar(AuthDTO.Login dto) {
  var usuario=usuarios.findByEmail(normalizar(dto.email()));
  boolean confere=usuario.isPresent() ? senhas.conferir(dto.senha(),usuario.get().getSenhaHash()) : senhas.conferir(dto.senha(),DUMMY_HASH);
  if(!confere||usuario.isEmpty()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Email ou senha incorretos.");
  return iniciar(usuario.get());
 }
 private AuthDTO.Sessao iniciar(Usuario usuario) {
  byte[] bytes=new byte[32];random.nextBytes(bytes);
  String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  var sessao=new SessaoUsuario();sessao.setUsuarioId(usuario.getId());sessao.setTokenHash(hash(token));sessao.setExpiraEm(Instant.now().plus(Duration.ofDays(30)));sessoes.save(sessao);
  return new AuthDTO.Sessao(token,sessao.getExpiraEm(),conta(usuario));
 }
 public Long autenticar(String token) {
  if(token==null||!token.matches("[A-Za-z0-9_-]{43}")) throw invalida();
  var sessao=sessoes.findByTokenHash(hash(token)).filter(s->s.getExpiraEm().isAfter(Instant.now())).orElseThrow(this::invalida);
  return sessao.getUsuarioId();
 }
 public AuthDTO.Conta conta(Long id) { return conta(usuarios.findById(id).orElseThrow(this::invalida)); }
 private AuthDTO.Conta conta(Usuario usuario) { return new AuthDTO.Conta(usuario.getId(),usuario.getNome(),usuario.getEmail(),usuario.getFotoUrl()); }
 public AuthDTO.Conta editarPerfil(Long id,AuthDTO.Perfil dto) {
  var usuario=usuarios.findById(id).orElseThrow(this::invalida);
  usuario.setNome(dto.nome().trim());usuario.setFotoUrl(dto.fotoUrl()==null?null:dto.fotoUrl().trim());
  return conta(usuarios.saveAndFlush(usuario));
 }
 public void sair(String token) { if(token!=null) sessoes.deleteByTokenHash(hash(token)); }
 private ResponseStatusException invalida() { return new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sessao expirada. Entre novamente."); }
 public static String hash(String token) {
  try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
  catch(NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
 }
}
