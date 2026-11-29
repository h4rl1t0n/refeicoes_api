package com.harliton.refeicoes_api.service;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.harliton.refeicoes_api.dto.*;
import com.harliton.refeicoes_api.model.CardapioItem;
import com.harliton.refeicoes_api.repository.*;
import com.harliton.refeicoes_api.security.UsuarioAtual;
import lombok.RequiredArgsConstructor;
@Service @Transactional @RequiredArgsConstructor
public class CardapioService {
 private final CardapioRepository planos;
 private final ReceitaRepository receitas;
 private final UsuarioRepository usuarios;
 private final UsuarioAtual usuario;
 private final ListaCompraService compras;
 public static LocalDate segunda(LocalDate dia){return dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));}
 public List<CardapioDTO.Item> listar(LocalDate inicio){return semana(inicio).stream().map(this::dto).toList();}
 private List<CardapioItem> semana(LocalDate inicio){var dia=segunda(inicio);return planos.findByUsuarioIdAndDiaBetweenOrderByDiaAscRefeicaoAsc(usuario.id(),dia,dia.plusDays(6));}
 public CardapioDTO.Item salvar(CardapioDTO.Salvar pedido){
  usuarios.bloquear(usuario.id());
  var receita=receitas.findById(pedido.receitaId()).orElseThrow(()->erro("Receita nao encontrada."));
  var item=planos.findByUsuarioIdAndDiaAndRefeicao(usuario.id(),pedido.dia(),pedido.refeicao()).orElseGet(CardapioItem::new);
  if(!Objects.equals(item.getReceitaId(),pedido.receitaId())||item.getPorcoes()!=pedido.porcoes())item.setComprasGeradas(false);
  item.setUsuarioId(usuario.id());item.setDia(pedido.dia());item.setRefeicao(pedido.refeicao());item.setReceitaId(receita.getId());
  item.setReceitaTitulo(receita.getTitulo());item.setPorcoes(pedido.porcoes());return dto(planos.saveAndFlush(item));
 }
 public void remover(Long id){usuarios.bloquear(usuario.id());planos.delete(planos.findByIdAndUsuarioId(id,usuario.id()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Refeicao nao encontrada.")));}
 public CardapioDTO.ResultadoCompras gerarCompras(LocalDate inicio){
  usuarios.bloquear(usuario.id());
  var pendentes=semana(inicio).stream().filter(i->!i.isComprasGeradas()).toList();
  if(pendentes.isEmpty())return new CardapioDTO.ResultadoCompras(0);
  Map<Long,Integer> porcoes=new LinkedHashMap<>();
  for(var item:pendentes){
   if(item.getReceitaId()==null||!receitas.existsById(item.getReceitaId()))throw erro("Substitua as receitas removidas do cardapio antes de gerar as compras.");
   porcoes.merge(item.getReceitaId(),item.getPorcoes(),Integer::sum);
  }
  compras.adicionarReceitas(new CompraReceitasDTO(porcoes.entrySet().stream().map(e->new CompraReceitasDTO.Selecao(e.getKey(),e.getValue())).toList()));
  for(var item:pendentes){item.setComprasGeradas(true);planos.save(item);}
  return new CardapioDTO.ResultadoCompras(pendentes.size());
 }
 private CardapioDTO.Item dto(CardapioItem i){return new CardapioDTO.Item(i.getId(),i.getDia(),i.getRefeicao(),i.getReceitaId(),i.getReceitaTitulo(),i.getPorcoes(),i.getReceitaId()!=null&&receitas.existsById(i.getReceitaId()),i.isComprasGeradas());}
 private ResponseStatusException erro(String m){return new ResponseStatusException(HttpStatus.BAD_REQUEST,m);}
}
