package com.harliton.refeicoes_api.security;
import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.harliton.refeicoes_api.service.AuthService;

class AuthFilterTest {
    private final AuthFilter filter=new AuthFilter(new AuthService(null,null,null) {
        @Override public Long autenticar(String token) {if(token.equals("valido"))return 42L;throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);}
    });
    private MockHttpServletResponse executar(String method,String path,String token,AtomicBoolean chegou) throws Exception {
        var request=new MockHttpServletRequest(method,path);request.setServletPath(path);
        if(token!=null)request.addHeader("Authorization","Bearer "+token);
        request.setParameter("usuarioId","99");
        var response=new MockHttpServletResponse();
        filter.doFilter(request,response,(req,res)->{chegou.set(true);assertEquals(42L,req.getAttribute("usuarioId"));});
        return response;
    }
    @Test void bloqueiaChamadasSemTokenOuComTokenInvalido() throws Exception {
        var chegou=new AtomicBoolean();assertEquals(401,executar("GET","/api/lista-compras",null,chegou).getStatus());
        assertFalse(chegou.get());assertEquals(401,executar("GET","/api/receitas","invalido",chegou).getStatus());
        assertFalse(chegou.get());
    }
    @Test void identidadeVemDaSessaoENaoDoParametro() throws Exception {
        var chegou=new AtomicBoolean();assertEquals(200,executar("GET","/api/lista-compras","valido",chegou).getStatus());assertTrue(chegou.get());
    }
    @Test void caminhoCodificadoNaoContornaAutenticacao() throws Exception {
        var request=new MockHttpServletRequest("GET","/%61pi/lista-compras");request.setServletPath("/api/lista-compras");
        var response=new MockHttpServletResponse();var chegou=new AtomicBoolean();
        filter.doFilter(request,response,(a,b)->chegou.set(true));assertFalse(chegou.get());assertEquals(401,response.getStatus());
    }
    @Test void loginPublicoSoAceitaPostEAplicaLimite() throws Exception {
        for(int i=0;i<20;i++) {
            var request=new MockHttpServletRequest("POST","/api/auth/entrar");request.setServletPath("/api/auth/entrar");
            var response=new MockHttpServletResponse();var chegou=new AtomicBoolean();
            filter.doFilter(request,response,(a,b)->chegou.set(true));assertTrue(chegou.get());
        }
        var response=new MockHttpServletResponse();var request=new MockHttpServletRequest("POST","/api/auth/entrar");request.setServletPath("/api/auth/entrar");
        filter.doFilter(request,response,(a,b)->fail("Nao deve passar do limite"));assertEquals(429,response.getStatus());
        assertEquals(401,executar("GET","/api/auth/entrar",null,new AtomicBoolean()).getStatus());
    }
    @Test void imagemPublicaNaoPermiteUploadAnonimo() throws Exception {
        var request=new MockHttpServletRequest("GET","/api/imagens/12345678-1234-1234-1234-123456789abc.jpg");request.setServletPath(request.getRequestURI());
        var chegou=new AtomicBoolean();filter.doFilter(request,new MockHttpServletResponse(),(a,b)->chegou.set(true));assertTrue(chegou.get());
        assertEquals(401,executar("POST","/api/imagens",null,new AtomicBoolean()).getStatus());
    }
}
