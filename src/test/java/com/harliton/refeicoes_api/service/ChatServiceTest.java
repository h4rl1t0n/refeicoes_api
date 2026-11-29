package com.harliton.refeicoes_api.service;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;
import com.harliton.refeicoes_api.chat.ChatEvento;
import com.harliton.refeicoes_api.push.PushMensagemEvento;
import com.harliton.refeicoes_api.dto.ChatDTO;
import com.harliton.refeicoes_api.model.*;
import com.harliton.refeicoes_api.repository.*;
import com.harliton.refeicoes_api.security.UsuarioAtual;

class ChatServiceTest {
    @org.junit.jupiter.api.io.TempDir java.nio.file.Path pasta;
    private final Map<Long,ChatConversa> conversas=new HashMap<>();
    private final Map<Long,ChatMensagem> mensagens=new HashMap<>();
    private final Map<Long,Usuario> usuarios=new HashMap<>();
    private final Map<Long,Receita> receitas=new HashMap<>();
    private final List<Object> eventos=new ArrayList<>();
    private long eu=1,seqConversa,seqMensagem;
    @SuppressWarnings("unchecked") private <T> T proxy(Class<T> tipo,java.lang.reflect.InvocationHandler handler){return (T)Proxy.newProxyInstance(tipo.getClassLoader(),new Class<?>[]{tipo},handler);}
    private final ChatConversaRepository conversaRepo=proxy(ChatConversaRepository.class,(p,m,a)->switch(m.getName()) {
        case "findById","bloquear" -> Optional.ofNullable(conversas.get(a[0]));
        case "findByUsuarioAIdAndUsuarioBId" -> conversas.values().stream().filter(c->c.getUsuarioAId().equals(a[0])&&c.getUsuarioBId().equals(a[1])).findFirst();
        case "save","saveAndFlush" -> {var c=(ChatConversa)a[0];if(c.getId()==null)c.setId(++seqConversa);conversas.put(c.getId(),c);yield c;}
        case "listar" -> conversas.values().stream().filter(c->c.getUsuarioAId().equals(a[0])||c.getUsuarioBId().equals(a[0])).sorted(Comparator.comparing(ChatConversa::getAtualizadoEm).reversed()).skip(((Pageable)a[1]).getOffset()).limit(((Pageable)a[1]).getPageSize()).toList();
        default -> throw new UnsupportedOperationException(m.getName());
    });
    private final ChatMensagemRepository mensagemRepo=proxy(ChatMensagemRepository.class,(p,m,a)->switch(m.getName()) {
        case "findByRemetenteIdAndClienteId" -> mensagens.values().stream().filter(v->v.getRemetenteId().equals(a[0])&&v.getClienteId().equals(a[1])).findFirst();
        case "findFirstByConversaIdOrderByIdDesc" -> mensagens.values().stream().filter(v->v.getConversaId().equals(a[0])).max(Comparator.comparing(ChatMensagem::getId));
        case "findByIdAndConversaId" -> Optional.ofNullable(mensagens.get(a[0])).filter(v->v.getConversaId().equals(a[1]));
        case "saveAndFlush" -> {var v=(ChatMensagem)a[0];v.setId(++seqMensagem);mensagens.put(v.getId(),v);yield v;}
        case "historico" -> mensagens.values().stream().filter(v->v.getConversaId().equals(a[0])&&(a[1]==null||v.getId()<(Long)a[1])).sorted(Comparator.comparing(ChatMensagem::getId).reversed()).limit(((Pageable)a[2]).getPageSize()).toList();
        case "naoLidas" -> contar((Long)a[0],(Long)a[1],(Long)a[2]);
        case "totalNaoLidas" -> conversas.values().stream().filter(c->c.getUsuarioAId().equals(a[0])||c.getUsuarioBId().equals(a[0])).mapToLong(c->contar(c.getId(),(Long)a[0],c.getUsuarioAId().equals(a[0])?c.getUltimaLidaA():c.getUltimaLidaB())).sum();
        default -> throw new UnsupportedOperationException(m.getName());
    });
    private long contar(Long conversa,Long usuario,long ultima){return mensagens.values().stream().filter(v->v.getConversaId().equals(conversa)&&!v.getRemetenteId().equals(usuario)&&v.getId()>ultima).count();}
    private final UsuarioRepository usuarioRepo=proxy(UsuarioRepository.class,(p,m,a)->switch(m.getName()) {
        case "findById" -> Optional.ofNullable(usuarios.get(a[0]));
        case "bloquear" -> a[0];
        case "findByIdNotAndNomeContainingIgnoreCaseOrderByNomeAscIdAsc" -> usuarios.values().stream().filter(u->!u.getId().equals(a[0])&&u.getNome().toLowerCase().contains(((String)a[1]).toLowerCase())).toList();
        default -> throw new UnsupportedOperationException(m.getName());
    });
    private final ReceitaRepository receitaRepo=proxy(ReceitaRepository.class,(p,m,a)->switch(m.getName()) {
        case "findById" -> Optional.ofNullable(receitas.get(a[0]));
        case "existsById" -> receitas.containsKey(a[0]);
        default -> throw new UnsupportedOperationException(m.getName());
    });
    private final ChatService service=new ChatService(conversaRepo,mensagemRepo,usuarioRepo,receitaRepo,new UsuarioAtual(){@Override public Long id(){return eu;}},eventos::add,null);
    ChatServiceTest(){for(long id=1;id<=3;id++){var u=new Usuario();u.setId(id);u.setNome("Pessoa "+id);u.setEmail("privado"+id+"@exemplo.com");usuarios.put(id,u);}var r=new Receita();r.setId(7L);r.setTitulo("Bolo");r.setImagemUrl("https://example.com/bolo.jpg");receitas.put(7L,r);}
    private ChatDTO.Enviar texto(String valor){return new ChatDTO.Enviar(UUID.randomUUID(),valor,null);}
    private ChatService comFotos(){return new ChatService(conversaRepo,mensagemRepo,usuarioRepo,receitaRepo,new UsuarioAtual(){@Override public Long id(){return eu;}},eventos::add,new ChatFotoService(pasta.toString()));}
    private org.springframework.mock.web.MockMultipartFile png() throws Exception {
        var bytes=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(10,10,java.awt.image.BufferedImage.TYPE_INT_RGB),"png",bytes);
        return new org.springframework.mock.web.MockMultipartFile("arquivo","prato.png","image/png",bytes.toByteArray());
    }
    @Test void respostaSoPodeReferenciarMensagemDaMesmaConversa(){
        var c=service.abrir(2L);var original=service.enviar(c.id(),texto("Original"));eu=2;
        var resposta=service.enviar(c.id(),new ChatDTO.Enviar(UUID.randomUUID(),"Resposta",null,original.id()));
        assertEquals(original.id(),resposta.resposta().id());assertEquals("Original",resposta.resposta().resumo());assertEquals(1L,resposta.resposta().remetenteId());
        eu=1;var outra=service.abrir(3L);
        assertThrows(ResponseStatusException.class,()->service.enviar(outra.id(),new ChatDTO.Enviar(UUID.randomUUID(),"Nao pode",null,original.id())));
    }
    @Test void silenciarEIndividualENaoApagaNemMarcaHistorico(){
        var c=service.abrir(2L);service.enviar(c.id(),texto("Oi"));
        assertTrue(service.preferencias(c.id(),true).silenciada());
        eu=2;assertFalse(service.obter(c.id()).silenciada());assertEquals(1,service.total().naoLidas());
        assertTrue(service.preferencias(c.id(),true).silenciada());
        eu=1;assertFalse(service.preferencias(c.id(),false).silenciada());
        eu=3;assertThrows(ResponseStatusException.class,()->service.preferencias(c.id(),false));
    }
    @Test void fotoPrivadaTemLegendaRespostaERetentativaSemDuplicar() throws Exception {
        var s=comFotos();var c=s.abrir(2L);var original=s.enviar(c.id(),texto("Veja meu prato"));
        var pedido=new ChatDTO.Enviar(UUID.randomUUID(),"Ficou pronto!",null,original.id());
        var foto=s.enviarFoto(c.id(),pedido,png());
        assertEquals("FOTO",foto.tipo());assertEquals("Ficou pronto!",foto.texto());assertEquals(original.id(),foto.resposta().id());
        assertEquals(foto.id(),s.enviarFoto(c.id(),pedido,png()).id());
        try(var arquivos=java.nio.file.Files.list(pasta)){assertEquals(1,arquivos.count());}
        assertTrue(java.nio.file.Files.isRegularFile(s.foto(c.id(),foto.id())));
        eu=2;assertTrue(java.nio.file.Files.isRegularFile(s.foto(c.id(),foto.id())));
        eu=3;assertThrows(ResponseStatusException.class,()->s.foto(c.id(),foto.id()));
        assertThrows(ResponseStatusException.class,()->s.enviarFoto(c.id(),pedido,png()));
    }
    @Test void arquivoInvalidoNaoCriaMensagem() {
        var s=comFotos();var c=s.abrir(2L);
        assertThrows(ResponseStatusException.class,()->s.enviarFoto(c.id(),texto("Foto"),new org.springframework.mock.web.MockMultipartFile("arquivo","falso.jpg","image/jpeg",new byte[]{1,2,3})));
        assertTrue(mensagens.isEmpty());
    }
    @Test void abrirNasDuasDirecoesNaoDuplicaConversa(){
        var a=service.abrir(2L);eu=2;var b=service.abrir(1L);assertEquals(a.id(),b.id());assertEquals(1,conversas.size());assertEquals(1L,b.pessoa().id());
    }
    @Test void impedeConversaConsigoMesmoEPessoaInexistente(){
        assertThrows(ResponseStatusException.class,()->service.abrir(1L));assertThrows(ResponseStatusException.class,()->service.abrir(999L));assertTrue(conversas.isEmpty());
    }
    @Test void terceiroNaoPodeLerEnviarOuMarcarConversaAlheia(){
        var c=service.abrir(2L);var m=service.enviar(c.id(),texto("Segredo"));eu=3;
        assertEquals(404,assertThrows(ResponseStatusException.class,()->service.obter(c.id())).getStatusCode().value());
        assertThrows(ResponseStatusException.class,()->service.historico(c.id(),null));
        assertThrows(ResponseStatusException.class,()->service.enviar(c.id(),texto("Invasao")));
        assertThrows(ResponseStatusException.class,()->service.ler(c.id(),m.id()));assertTrue(service.listar(0).isEmpty());assertEquals(0,service.total().naoLidas());
    }
    @Test void contadorDeNaoLidasSoMudaComMarcacaoExplicitaEMonotonica(){
        var c=service.abrir(2L);var primeira=service.enviar(c.id(),texto("Ola"));service.enviar(c.id(),texto("Tudo bem?"));assertEquals(0,service.total().naoLidas());
        eu=2;assertEquals(2,service.total().naoLidas());service.historico(c.id(),null);assertEquals(2,service.total().naoLidas());
        service.ler(c.id(),primeira.id());assertEquals(1,service.total().naoLidas());
        var ultima=service.historico(c.id(),null).get(0);service.ler(c.id(),ultima.id());service.ler(c.id(),primeira.id());assertEquals(0,service.total().naoLidas());
        eu=1;assertEquals(ultima.id().longValue(),service.obter(c.id()).ultimaLidaPeloOutro());
    }
    @Test void cursorDeOutraConversaNaoPodeMarcarMensagensComoLidas(){
        var a=service.abrir(2L);var b=service.abrir(3L);var m=service.enviar(b.id(),texto("Outra conversa"));
        assertThrows(ResponseStatusException.class,()->service.ler(a.id(),m.id()));
    }
    @Test void tentativasRepetidasDoMesmoEnvioNaoDuplicamMensagem(){
        var c=service.abrir(2L);var pedido=texto("Ola");var a=service.enviar(c.id(),pedido);var b=service.enviar(c.id(),pedido);
        assertEquals(a.id(),b.id());assertEquals(1,mensagens.size());assertEquals(1,eventos.stream().filter(e->e instanceof ChatEvento ce&&ce.tipo().equals("mensagem")).count());
        var push=eventos.stream().filter(PushMensagemEvento.class::isInstance).map(PushMensagemEvento.class::cast).toList();
        assertEquals(1,push.size());assertEquals(2L,push.get(0).destinatarioId());assertEquals(a.id(),push.get(0).mensagemId());
        var outra=service.abrir(3L);assertThrows(ResponseStatusException.class,()->service.enviar(outra.id(),pedido));
    }
    @Test void cartaoMantemHistoricoMesmoDepoisDeExcluirReceita(){
        var c=service.abrir(2L);var m=service.enviar(c.id(),new ChatDTO.Enviar(UUID.randomUUID(),"Experimente!",7L));
        assertEquals("RECEITA",m.tipo());assertEquals("Bolo",m.receita().titulo());assertTrue(m.receita().disponivel());
        var push=eventos.stream().filter(PushMensagemEvento.class::isInstance).map(PushMensagemEvento.class::cast).findFirst().orElseThrow();
        assertEquals("Compartilhou uma receita: Bolo",push.corpo());assertEquals(2L,push.destinatarioId());
        receitas.remove(7L);var historico=service.historico(c.id(),null);assertFalse(historico.get(0).receita().disponivel());assertEquals("Bolo",historico.get(0).receita().titulo());
    }
    @Test void rejeitaMensagemVaziaEReceitaInexistente(){
        var c=service.abrir(2L);assertThrows(ResponseStatusException.class,()->service.enviar(c.id(),texto("   ")));
        assertThrows(ResponseStatusException.class,()->service.enviar(c.id(),new ChatDTO.Enviar(UUID.randomUUID(),null,999L)));assertTrue(mensagens.isEmpty());
    }
    @Test void historicoPaginadoNaoRepeteMensagens(){
        var c=service.abrir(2L);for(int i=0;i<60;i++)service.enviar(c.id(),texto("Mensagem "+i));
        var primeira=service.historico(c.id(),null);var segunda=service.historico(c.id(),primeira.get(primeira.size()-1).id());
        assertEquals(50,primeira.size());assertEquals(10,segunda.size());assertTrue(segunda.get(0).id()<primeira.get(49).id());
    }
    @Test void fotoDoPerfilApareceNaBuscaENaConversa(){
        usuarios.get(2L).setFotoUrl("https://example.com/perfil.jpg");
        assertEquals("https://example.com/perfil.jpg",service.abrir(2L).pessoa().fotoUrl());
        assertEquals("https://example.com/perfil.jpg",service.buscarPessoas("Pessoa 2").get(0).fotoUrl());
    }
    @Test void buscaExigeNomeEJamaisRetornaEmail(){
        assertTrue(service.buscarPessoas("").isEmpty());assertTrue(service.buscarPessoas("p").isEmpty());
        var pessoas=service.buscarPessoas("Pessoa");assertEquals(2,pessoas.size());assertFalse(pessoas.stream().anyMatch(p->p.id()==1));
        assertFalse(java.util.Arrays.stream(ChatDTO.Pessoa.class.getRecordComponents()).anyMatch(c -> c.getName().equals("email")));
    }
}
