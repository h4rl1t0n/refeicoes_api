package com.harliton.refeicoes_api.service;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import com.harliton.refeicoes_api.dto.AuthDTO;
import com.harliton.refeicoes_api.model.*;
import com.harliton.refeicoes_api.repository.*;
import com.harliton.refeicoes_api.security.Senhas;

class AuthServiceTest {
    private final Map<String,Usuario> usuarios = new HashMap<>();
    private final Map<String,SessaoUsuario> sessoes = new HashMap<>();
    private final UsuarioRepository usuarioRepo = (UsuarioRepository) Proxy.newProxyInstance(
        UsuarioRepository.class.getClassLoader(), new Class<?>[]{UsuarioRepository.class}, (proxy, method, args) -> {
            return switch(method.getName()) {
                case "existsByEmail" -> usuarios.containsKey(args[0]);
                case "findByEmail" -> Optional.ofNullable(usuarios.get(args[0]));
                case "findById" -> usuarios.values().stream().filter(u -> u.getId().equals(args[0])).findFirst();
                case "saveAndFlush" -> {
                    var u=(Usuario) args[0];if(u.getId()==null)u.setId((long)usuarios.size()+1);usuarios.put(u.getEmail(),u);yield u;
                }
                default -> throw new UnsupportedOperationException(method.getName());
            };
        });
    private final SessaoUsuarioRepository sessaoRepo = (SessaoUsuarioRepository) Proxy.newProxyInstance(
        SessaoUsuarioRepository.class.getClassLoader(), new Class<?>[]{SessaoUsuarioRepository.class}, (proxy, method, args) -> {
            return switch(method.getName()) {
                case "findByTokenHash" -> Optional.ofNullable(sessoes.get(args[0]));
                case "save" -> {var s=(SessaoUsuario) args[0];s.setId((long)sessoes.size()+1);sessoes.put(s.getTokenHash(),s);yield s;}
                case "deleteByTokenHash" -> {sessoes.remove(args[0]);yield null;}
                default -> throw new UnsupportedOperationException(method.getName());
            };
        });
    private final Senhas senhas = new Senhas();
    private final AuthService service = new AuthService(usuarioRepo,sessaoRepo,senhas);
    private AuthDTO.Sessao cadastrar() { return service.cadastrar(new AuthDTO.Cadastro(" Harliton "," Harliton@exemplo.com ","Senha-segura-123")); }

    @Test void cadastroNormalizaEmailEArmazenaSomenteHashes() {
        var sessao=cadastrar();
        assertEquals("harliton@exemplo.com",sessao.usuario().email());
        assertEquals("Harliton",sessao.usuario().nome());
        assertEquals(43,sessao.token().length());
        assertFalse(sessoes.containsKey(sessao.token()));
        assertTrue(sessoes.containsKey(AuthService.hash(sessao.token())));
        var hash=usuarios.values().iterator().next().getSenhaHash();
        assertNotEquals("Senha-segura-123",hash);
        assertTrue(senhas.conferir("Senha-segura-123",hash));
        assertEquals(sessao.usuario().id(),service.autenticar(sessao.token()));
    }
    @Test void loginCorretoCriaTokenDiferenteELogoutRevogaSomenteASessao() {
        var primeira=cadastrar();
        var segunda=service.entrar(new AuthDTO.Login("HARLITON@exemplo.com","Senha-segura-123"));
        assertNotEquals(primeira.token(),segunda.token());
        service.sair(primeira.token());
        assertThrows(ResponseStatusException.class,()->service.autenticar(primeira.token()));
        assertEquals(segunda.usuario().id(),service.autenticar(segunda.token()));
    }
    @Test void senhaIncorretaEContaInexistenteRetornamMesmoErro() {
        cadastrar();
        var a=assertThrows(ResponseStatusException.class,()->service.entrar(new AuthDTO.Login("harliton@exemplo.com","incorreta")));
        var b=assertThrows(ResponseStatusException.class,()->service.entrar(new AuthDTO.Login("naoexiste@exemplo.com","incorreta")));
        assertEquals(401,a.getStatusCode().value());assertEquals(a.getReason(),b.getReason());
    }
    @Test void tokenExpiradoOuMalformadoNaoAutentica() {
        var sessao=cadastrar();
        sessoes.get(AuthService.hash(sessao.token())).setExpiraEm(Instant.now().minusSeconds(1));
        assertThrows(ResponseStatusException.class,()->service.autenticar(sessao.token()));
        assertThrows(ResponseStatusException.class,()->service.autenticar("token-falso"));
        assertThrows(ResponseStatusException.class,()->service.autenticar(null));
    }
    @Test void emailRepetidoNaoCriaOutraConta() {
        cadastrar();
        var ex=assertThrows(ResponseStatusException.class,this::cadastrar);
        assertEquals(409,ex.getStatusCode().value());assertEquals(1,usuarios.size());
    }
    @Test void hashesTemSaisIndependentesERejeitamSenhaErrada() {
        var a=senhas.criar("mesma senha");var b=senhas.criar("mesma senha");
        assertNotEquals(a,b);assertTrue(senhas.conferir("mesma senha",a));
        assertFalse(senhas.conferir("outra senha",a));assertFalse(senhas.conferir("senha","invalido"));
    }
 @Test void editarPerfilMantemIdEmailSenhaESessao() {
  var sessao=cadastrar();var original=usuarios.get(sessao.usuario().email());var senha=original.getSenhaHash();
  var perfil=service.editarPerfil(sessao.usuario().id(),new AuthDTO.Perfil(" Novo nome ","https://example.com/foto.jpg"));
  assertEquals(sessao.usuario().id(),perfil.id());assertEquals("Novo nome",perfil.nome());assertEquals(sessao.usuario().email(),perfil.email());assertEquals("https://example.com/foto.jpg",perfil.fotoUrl());
  assertEquals(senha,original.getSenhaHash());assertEquals(perfil.id(),service.autenticar(sessao.token()));
  assertNull(service.editarPerfil(perfil.id(),new AuthDTO.Perfil("Novo nome",null)).fotoUrl());
 }
}
