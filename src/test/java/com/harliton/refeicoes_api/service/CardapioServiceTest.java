package com.harliton.refeicoes_api.service;
import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import com.harliton.refeicoes_api.dto.*;
import com.harliton.refeicoes_api.model.*;
import com.harliton.refeicoes_api.repository.*;
import com.harliton.refeicoes_api.security.UsuarioAtual;

class CardapioServiceTest {
 long eu=1,sequencia=0;boolean falharCompras=false;
 final Map<Long,CardapioItem> itens=new HashMap<>();
 final Map<Long,Receita> receitas=new HashMap<>();
 final List<CompraReceitasDTO> pedidos=new ArrayList<>();
 @SuppressWarnings("unchecked") <T>T proxy(Class<T> c,InvocationHandler h){return(T)Proxy.newProxyInstance(c.getClassLoader(),new Class<?>[]{c},h);}
 final CardapioRepository planoRepo=proxy(CardapioRepository.class,(p,m,a)->switch(m.getName()){
  case "findByUsuarioIdAndDiaBetweenOrderByDiaAscRefeicaoAsc"->itens.values().stream().filter(i->i.getUsuarioId().equals(a[0])&&!i.getDia().isBefore((LocalDate)a[1])&&!i.getDia().isAfter((LocalDate)a[2])).toList();
  case "findByUsuarioIdAndDiaAndRefeicao"->itens.values().stream().filter(i->i.getUsuarioId().equals(a[0])&&i.getDia().equals(a[1])&&i.getRefeicao().equals(a[2])).findFirst();
  case "findByIdAndUsuarioId"->Optional.ofNullable(itens.get(a[0])).filter(i->i.getUsuarioId().equals(a[1]));
  case "save","saveAndFlush"->{var item=(CardapioItem)a[0];if(item.getId()==null)item.setId(++sequencia);itens.put(item.getId(),item);yield item;}
  case "delete"->{itens.remove(((CardapioItem)a[0]).getId());yield null;}
  default->throw new UnsupportedOperationException(m.getName());
 });
 final ReceitaRepository receitaRepo=proxy(ReceitaRepository.class,(p,m,a)->switch(m.getName()){
  case "findById"->Optional.ofNullable(receitas.get(a[0]));case "existsById"->receitas.containsKey(a[0]);default->throw new UnsupportedOperationException(m.getName());
 });
 final UsuarioRepository usuarioRepo=proxy(UsuarioRepository.class,(p,m,a)->a[0]);
 final ListaCompraService compras=new ListaCompraService(null,null,null){@Override public List<ListaCompraItemDTO> adicionarReceitas(CompraReceitasDTO pedido){if(falharCompras)throw new IllegalStateException("Falha simulada");pedidos.add(pedido);return List.of();}};
 final CardapioService service=new CardapioService(planoRepo,receitaRepo,usuarioRepo,new UsuarioAtual(){@Override public Long id(){return eu;}},compras);
 final LocalDate segunda=LocalDate.of(2026,12,28);
 CardapioServiceTest(){var receita=new Receita();receita.setId(10L);receita.setTitulo("Bolo");receitas.put(10L,receita);}
 CardapioDTO.Item salvar(LocalDate dia,String refeicao,int porcoes){return service.salvar(new CardapioDTO.Salvar(dia,refeicao,10L,porcoes));}
 @Test void semanaCruzaAnoSemIncluirDiasDeOutrasSemanas(){
  salvar(segunda,"ALMOCO",2);salvar(segunda.plusDays(6),"JANTAR",3);salvar(segunda.plusDays(7),"JANTAR",3);
  assertEquals(segunda,CardapioService.segunda(LocalDate.of(2027,1,3)));assertEquals(2,service.listar(segunda.plusDays(4)).size());
 }
 @Test void planoEPrivadoDaConta(){
  var item=salvar(segunda,"ALMOCO",2);eu=2;assertTrue(service.listar(segunda).isEmpty());
  assertThrows(ResponseStatusException.class,()->service.remover(item.id()));
  assertEquals(0,service.gerarCompras(segunda).refeicoesAdicionadas());assertTrue(pedidos.isEmpty());
 }
 @Test void comprasSomamReceitasRepetidasERetentativaNaoDuplica(){
  salvar(segunda,"ALMOCO",4);salvar(segunda.plusDays(1),"JANTAR",2);
  assertEquals(2,service.gerarCompras(segunda).refeicoesAdicionadas());
  assertEquals(1,pedidos.size());assertEquals(1,pedidos.get(0).receitas().size());assertEquals(6,pedidos.get(0).receitas().get(0).porcoes());
  assertEquals(0,service.gerarCompras(segunda).refeicoesAdicionadas());assertEquals(1,pedidos.size());
 }
 @Test void salvarMesmoSlotNaoDuplicaNemGeraComprasNovamenteSemMudanca(){
  var a=salvar(segunda,"ALMOCO",2);service.gerarCompras(segunda);
  var b=salvar(segunda,"ALMOCO",2);assertEquals(a.id(),b.id());assertTrue(b.comprasGeradas());
  var c=salvar(segunda,"ALMOCO",3);assertFalse(c.comprasGeradas());assertEquals(1,itens.size());
  assertEquals(1,service.gerarCompras(segunda).refeicoesAdicionadas());assertEquals(3,pedidos.get(1).receitas().get(0).porcoes());
 }
 @Test void receitaRemovidaExigeSubstituicaoSemComprasParciais(){
  salvar(segunda,"ALMOCO",2);receitas.clear();assertFalse(service.listar(segunda).get(0).disponivel());
  assertThrows(ResponseStatusException.class,()->service.gerarCompras(segunda));assertTrue(pedidos.isEmpty());assertFalse(itens.values().iterator().next().isComprasGeradas());
 }
 @Test void falhaNaListaMantemPlanoPendenteParaNovaTentativa(){
  salvar(segunda,"ALMOCO",2);falharCompras=true;assertThrows(IllegalStateException.class,()->service.gerarCompras(segunda));
  assertFalse(itens.values().iterator().next().isComprasGeradas());falharCompras=false;assertEquals(1,service.gerarCompras(segunda).refeicoesAdicionadas());
 }
}
