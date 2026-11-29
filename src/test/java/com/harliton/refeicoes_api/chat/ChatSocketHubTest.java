package com.harliton.refeicoes_api.chat;
import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.socket.*;
import com.harliton.refeicoes_api.service.AuthService;

class ChatSocketHubTest {
    private final Set<String> revogados=new HashSet<>();
    private final ChatSocketHub hub=new ChatSocketHub(new AuthService(null,null,null){
        @Override public Long autenticar(String token){if(revogados.contains(token))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);return Long.valueOf(token.substring(1));}
    });
    private static class Cliente {
        boolean aberto=true;final List<String> recebidos=new ArrayList<>();final WebSocketSession socket;
        Cliente(String id,Long usuario){Map<String,Object> attrs=new HashMap<>(Map.of("usuarioId",usuario,"token","t"+usuario));
            socket=(WebSocketSession)Proxy.newProxyInstance(WebSocketSession.class.getClassLoader(),new Class<?>[]{WebSocketSession.class},(p,m,a)->switch(m.getName()){
                case "getId"->id;case "isOpen"->aberto;case "getAttributes"->attrs;
                case "sendMessage"->{recebidos.add(((TextMessage)a[0]).getPayload());yield null;}
                case "close"->{aberto=false;yield null;}
                case "setTextMessageSizeLimit"->null;
                default->null;
            });
        }
    }
    @Test void eventosSaoEnviadosSomenteAosDoisParticipantes() throws Exception {
        var a=new Cliente("a",1L);var b=new Cliente("b",2L);var c=new Cliente("c",3L);
        hub.afterConnectionEstablished(a.socket);hub.afterConnectionEstablished(b.socket);hub.afterConnectionEstablished(c.socket);
        hub.publicar(new ChatEvento(1L,2L,10L,"mensagem"));
        assertEquals(2,a.recebidos.size());assertEquals(2,b.recebidos.size());assertEquals(1,c.recebidos.size());
        assertTrue(a.recebidos.get(1).contains("\"conversaId\":10"));
    }
    @Test void sessaoRevogadaNaoRecebeNovosEventos() throws Exception {
        var a=new Cliente("a",1L);hub.afterConnectionEstablished(a.socket);revogados.add("t1");
        hub.publicar(new ChatEvento(1L,2L,10L,"mensagem"));assertFalse(a.aberto);assertEquals(1,a.recebidos.size());
    }
    @Test void verificacaoPeriodicaEncerraSessoesRevogadasMesmoSemMensagens() throws Exception {
        var a=new Cliente("a",1L);hub.afterConnectionEstablished(a.socket);revogados.add("t1");hub.verificarSessoes();assertFalse(a.aberto);
    }
}
