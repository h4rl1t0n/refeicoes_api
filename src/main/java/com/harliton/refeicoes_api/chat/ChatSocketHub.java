package com.harliton.refeicoes_api.chat;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.harliton.refeicoes_api.service.AuthService;

import lombok.RequiredArgsConstructor;
@Component @RequiredArgsConstructor
public class ChatSocketHub extends TextWebSocketHandler {
 private final AuthService auth;

 private record Conexao(Long usuario,String token,WebSocketSession socket) {}

 private final Map<String,Conexao> conexoes=new ConcurrentHashMap<>();

 @Override public synchronized void afterConnectionEstablished(WebSocketSession session) throws Exception {
  Long usuario=(Long)session.getAttributes().get("usuarioId");String token=(String)session.getAttributes().get("token");
  if(usuario==null||token==null||conexoes.size()>=1000||conexoes.values().stream().filter(c->c.usuario().equals(usuario)).count()>=8) {session.close(CloseStatus.POLICY_VIOLATION);return;}
  if(!usuario.equals(auth.autenticar(token))) {session.close(CloseStatus.POLICY_VIOLATION);return;}
  session.setTextMessageSizeLimit(256);
  var conexao=new Conexao(usuario,token,new ConcurrentWebSocketSessionDecorator(session,5000,65536));
  conexoes.put(session.getId(),conexao);enviar(conexao,"{\"tipo\":\"conectado\"}");
 }

 @Override public void afterConnectionClosed(WebSocketSession session,CloseStatus status) {conexoes.remove(session.getId());}

 @Override public void handleTransportError(WebSocketSession session,Throwable exception) {fechar(session);}

 @Override protected void handleTextMessage(WebSocketSession session,TextMessage message) {
  var c=conexoes.get(session.getId());
  if(c==null)return;
  if(!"ping".equals(message.getPayload())) {fechar(session);return;}
  enviar(c,"{\"tipo\":\"pong\"}");
 }
 
 @TransactionalEventListener(phase=TransactionPhase.AFTER_COMMIT)
 public void publicar(ChatEvento evento) {
  String texto="{\"tipo\":\""+evento.tipo()+"\",\"conversaId\":"+evento.conversaId()+"}";
  for(var c:conexoes.values())if(c.usuario().equals(evento.usuarioA())||c.usuario().equals(evento.usuarioB()))enviar(c,texto);
 }
 @Scheduled(fixedDelay=30000)
 public void verificarSessoes() {for(var c:conexoes.values()) if(!valida(c))fechar(c.socket());}
 private boolean valida(Conexao c) {
  try {return c.socket().isOpen()&&c.usuario().equals(auth.autenticar(c.token()));}catch(RuntimeException ex){return false;}
 }
 private void enviar(Conexao c,String texto) {
  if(!valida(c)){fechar(c.socket());return;}
  try {c.socket().sendMessage(new TextMessage(texto));}catch(IOException|RuntimeException ex){fechar(c.socket());}
 }
 private void fechar(WebSocketSession session) {
  conexoes.remove(session.getId());
  try {session.close(CloseStatus.POLICY_VIOLATION);}catch(IOException|RuntimeException ignored){}
 }
}
