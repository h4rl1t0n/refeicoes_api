package com.harliton.refeicoes_api.service;
import java.time.Instant;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.harliton.refeicoes_api.chat.ChatEvento;
import com.harliton.refeicoes_api.push.PushMensagemEvento;
import com.harliton.refeicoes_api.dto.ChatDTO;
import com.harliton.refeicoes_api.model.*;
import com.harliton.refeicoes_api.repository.*;
import com.harliton.refeicoes_api.security.UsuarioAtual;
import lombok.RequiredArgsConstructor;
@Service @Transactional @RequiredArgsConstructor
public class ChatService {
 private final ChatConversaRepository conversas;
 private final ChatMensagemRepository mensagens;
 private final UsuarioRepository usuarios;
 private final ReceitaRepository receitas;
 private final UsuarioAtual usuario;
 private final ApplicationEventPublisher eventos;
 private final ChatFotoService fotos;
 public List<ChatDTO.Pessoa> buscarPessoas(String termo) {
  String busca=termo==null?"":termo.trim();
  if(busca.length()<2||busca.length()>100) return List.of();
  return usuarios.findByIdNotAndNomeContainingIgnoreCaseOrderByNomeAscIdAsc(usuario.id(),busca,PageRequest.of(0,20)).stream().map(u->new ChatDTO.Pessoa(u.getId(),u.getNome(),u.getFotoUrl())).toList();
 }
 public ChatDTO.Conversa abrir(Long outro) {
  Long eu=usuario.id();
  if(eu.equals(outro)) throw erro("Escolha outra pessoa para conversar.");
  usuarios.findById(outro).orElseThrow(this::naoEncontrada);
  Long a=Math.min(eu,outro),b=Math.max(eu,outro);
  usuarios.bloquear(a);
  var existente=conversas.findByUsuarioAIdAndUsuarioBId(a,b);
  if(existente.isPresent())return resumo(existente.get(),eu);
  ChatConversa c=new ChatConversa();c.setUsuarioAId(a);c.setUsuarioBId(b);c.setAtualizadoEm(Instant.now());
  conversas.saveAndFlush(c);publicar(c,"conversa");return resumo(c,eu);
 }
 public List<ChatDTO.Conversa> listar(int pagina) {
  return conversas.listar(usuario.id(),PageRequest.of(Math.max(0,pagina),30)).stream().map(c->resumo(c,usuario.id())).toList();
 }
 public ChatDTO.Conversa obter(Long id) {return resumo(acessar(id,false),usuario.id());}
 public ChatDTO.Total total(){return new ChatDTO.Total(mensagens.totalNaoLidas(usuario.id()));}
 public List<ChatDTO.Mensagem> historico(Long id,Long antes) {
  acessar(id,false);
  return mensagens.historico(id,antes,PageRequest.of(0,50)).stream().map(this::dto).toList();
 }
 public ChatDTO.Mensagem enviar(Long id,ChatDTO.Enviar pedido) {
  return enviarInterno(id,pedido,null);
 }
 public ChatDTO.Mensagem enviarFoto(Long id,ChatDTO.Enviar pedido,org.springframework.web.multipart.MultipartFile arquivo) {
  return enviarInterno(id,pedido,arquivo);
 }
 private ChatDTO.Mensagem enviarInterno(Long id,ChatDTO.Enviar pedido,org.springframework.web.multipart.MultipartFile arquivo) {
  ChatConversa c=acessar(id,true);
  Long eu=usuario.id();
  var repetida=mensagens.findByRemetenteIdAndClienteId(eu,pedido.clienteId());
  if(repetida.isPresent()) {
   if(!repetida.get().getConversaId().equals(id))throw erro("Este envio ja foi usado em outra conversa.");
   return dto(repetida.get());
  }
  String texto=pedido.texto()==null?null:pedido.texto().trim();
  if((texto==null||texto.isEmpty())&&pedido.receitaId()==null&&arquivo==null) throw erro("Escreva uma mensagem ou escolha uma receita ou foto.");
  if(pedido.respostaId()!=null) mensagens.findByIdAndConversaId(pedido.respostaId(),id).orElseThrow(()->erro("A resposta deve ser de uma mensagem desta conversa."));
  var m=new ChatMensagem();m.setConversaId(id);m.setRemetenteId(eu);m.setClienteId(pedido.clienteId());m.setTexto(texto==null||texto.isEmpty()?null:texto);m.setTipo(pedido.receitaId()==null?"TEXTO":"RECEITA");m.setCriadaEm(Instant.now());
  if(pedido.receitaId()!=null) {
   var receita=receitas.findById(pedido.receitaId()).orElseThrow(()->erro("Esta receita nao esta mais disponivel."));
   m.setReceitaId(receita.getId());m.setReceitaTitulo(receita.getTitulo());m.setReceitaImagemUrl(receita.getImagemUrl());
  }
  m.setRespostaId(pedido.respostaId());
  if(arquivo!=null){m.setFotoNome(fotos.salvar(arquivo));m.setTipo("FOTO");}
  try {
  mensagens.saveAndFlush(m);c.setAtualizadoEm(m.getCriadaEm());conversas.save(c);publicar(c,"mensagem");
  Long destinatario=c.getUsuarioAId().equals(eu)?c.getUsuarioBId():c.getUsuarioAId();
  String nome=usuarios.findById(eu).map(Usuario::getNome).orElse("Nova mensagem");
  String corpo=m.getFotoNome()!=null?"Enviou uma foto":m.getReceitaId()!=null?"Compartilhou uma receita: "+m.getReceitaTitulo():m.getTexto();
  eventos.publishEvent(new PushMensagemEvento(destinatario,c.getId(),m.getId(),limitar(nome,100),limitar(corpo,160)));
  return dto(m);
  } catch(RuntimeException ex){if(m.getFotoNome()!=null)fotos.remover(m.getFotoNome());throw ex;}
 }
 public ChatDTO.Conversa preferencias(Long id,boolean silenciada) {
  var c=acessar(id,true);
  if(c.getUsuarioAId().equals(usuario.id()))c.setSilenciadaA(silenciada);else c.setSilenciadaB(silenciada);
  conversas.save(c);publicar(c,"conversa");return resumo(c,usuario.id());
 }
 public java.nio.file.Path foto(Long id,Long mensagem) {
  acessar(id,false);
  var m=mensagens.findByIdAndConversaId(mensagem,id).orElseThrow(this::naoEncontrada);
  if(m.getFotoNome()==null)throw naoEncontrada();
  return fotos.buscar(m.getFotoNome());
 }
 public ChatDTO.Conversa ler(Long id,Long ultimaMensagem) {
  ChatConversa c=acessar(id,true);Long eu=usuario.id();
  mensagens.findByIdAndConversaId(ultimaMensagem,id).orElseThrow(()->erro("Mensagem nao pertence a esta conversa."));
  long atual=c.getUsuarioAId().equals(eu)?c.getUltimaLidaA():c.getUltimaLidaB();
  if(ultimaMensagem>atual) {
   if(c.getUsuarioAId().equals(eu))c.setUltimaLidaA(ultimaMensagem);else c.setUltimaLidaB(ultimaMensagem);
   conversas.save(c);publicar(c,"leitura");
  }
  return resumo(c,eu);
 }
 private ChatConversa acessar(Long id,boolean bloquear) {
  var c=(bloquear?conversas.bloquear(id):conversas.findById(id)).orElseThrow(this::naoEncontrada);
  Long eu=usuario.id();if(!eu.equals(c.getUsuarioAId())&&!eu.equals(c.getUsuarioBId()))throw naoEncontrada();return c;
 }
 private ChatDTO.Conversa resumo(ChatConversa c,Long eu) {
  boolean a=c.getUsuarioAId().equals(eu);Long outro=a?c.getUsuarioBId():c.getUsuarioAId();
  var pessoa=usuarios.findById(outro).orElseThrow(this::naoEncontrada);
  var ultima=mensagens.findFirstByConversaIdOrderByIdDesc(c.getId()).map(this::dto).orElse(null);
  return new ChatDTO.Conversa(c.getId(),new ChatDTO.Pessoa(pessoa.getId(),pessoa.getNome(),pessoa.getFotoUrl()),ultima,mensagens.naoLidas(c.getId(),eu,a?c.getUltimaLidaA():c.getUltimaLidaB()),a?c.getUltimaLidaB():c.getUltimaLidaA(),c.getAtualizadoEm(),a?c.isSilenciadaA():c.isSilenciadaB());
 }
 private ChatDTO.Mensagem dto(ChatMensagem m) {
  var receita=m.getReceitaId()==null?null:new ChatDTO.ReceitaCartao(m.getReceitaId(),m.getReceitaTitulo(),m.getReceitaImagemUrl(),receitas.existsById(m.getReceitaId()));
  var resposta=m.getRespostaId()==null?null:mensagens.findByIdAndConversaId(m.getRespostaId(),m.getConversaId()).map(r->new ChatDTO.Resposta(r.getId(),r.getRemetenteId(),limitar(r.getFotoNome()!=null?"Foto":r.getReceitaId()!=null?"Receita: "+r.getReceitaTitulo():r.getTexto(),160))).orElse(null);
  String foto=m.getFotoNome()==null?null:"chat/conversas/"+m.getConversaId()+"/mensagens/"+m.getId()+"/foto";
  return new ChatDTO.Mensagem(m.getId(),m.getConversaId(),m.getRemetenteId(),m.getClienteId(),m.getTipo(),m.getTexto(),receita,m.getCriadaEm(),foto,resposta);
 }
 private void publicar(ChatConversa c,String tipo) {eventos.publishEvent(new ChatEvento(c.getUsuarioAId(),c.getUsuarioBId(),c.getId(),tipo));}
 private String limitar(String texto,int limite) {
  if(texto==null)return "Nova mensagem";
  int pontos=texto.codePointCount(0,texto.length());
  return pontos<=limite?texto:texto.substring(0,texto.offsetByCodePoints(0,limite))+"…";
 }
 private ResponseStatusException naoEncontrada(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"Conversa ou pessoa nao encontrada.");}
 private ResponseStatusException erro(String motivo){return new ResponseStatusException(HttpStatus.BAD_REQUEST,motivo);}
}
