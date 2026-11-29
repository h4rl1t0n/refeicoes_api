package com.harliton.refeicoes_api.config;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.http.*;
import org.springframework.http.server.*;
import org.springframework.web.socket.*;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.web.socket.server.HandshakeInterceptor;
import com.harliton.refeicoes_api.chat.ChatSocketHub;
import lombok.RequiredArgsConstructor;
@Configuration @EnableWebSocket @EnableScheduling @RequiredArgsConstructor
public class ChatWebSocketConfig implements WebSocketConfigurer {
 private final ChatSocketHub hub;
 @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
  registry.addHandler(hub,"/api/chat/ws").addInterceptors(new HandshakeInterceptor(){
   @Override public boolean beforeHandshake(ServerHttpRequest request,ServerHttpResponse response,WebSocketHandler handler,Map<String,Object> attributes) {
    if(!(request instanceof ServletServerHttpRequest servlet)) {response.setStatusCode(HttpStatus.UNAUTHORIZED);return false;}
    Object usuario=servlet.getServletRequest().getAttribute("usuarioId");String header=request.getHeaders().getFirst("Authorization");
    if(!(usuario instanceof Long)||header==null||!header.startsWith("Bearer ")) {response.setStatusCode(HttpStatus.UNAUTHORIZED);return false;}
    attributes.put("usuarioId",usuario);attributes.put("token",header.substring(7));return true;
   }
   @Override public void afterHandshake(ServerHttpRequest request,ServerHttpResponse response,WebSocketHandler handler,@Nullable Exception exception) {}
  });
 }
}
