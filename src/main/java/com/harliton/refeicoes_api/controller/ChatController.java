package com.harliton.refeicoes_api.controller;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.validation.annotation.Validated;
import com.harliton.refeicoes_api.dto.ChatDTO;
import com.harliton.refeicoes_api.service.ChatService;
import lombok.RequiredArgsConstructor;
@RestController @RequestMapping("/api/chat") @RequiredArgsConstructor @Validated
@io.swagger.v3.oas.annotations.tags.Tag(name="Chat")
public class ChatController {
 private final ChatService service;
 @GetMapping("/pessoas") public List<ChatDTO.Pessoa> pessoas(@RequestParam(defaultValue="") @Size(max=100) String busca){return service.buscarPessoas(busca);}
 @GetMapping("/nao-lidas") public ChatDTO.Total total(){return service.total();}
 @GetMapping("/conversas") public List<ChatDTO.Conversa> listar(@RequestParam(defaultValue="0") @Min(0) @Max(100000) int pagina){return service.listar(pagina);}
 @PostMapping("/conversas") public ChatDTO.Conversa abrir(@Valid @RequestBody ChatDTO.Abrir dto){return service.abrir(dto.usuarioId());}
 @GetMapping("/conversas/{id}") public ChatDTO.Conversa obter(@PathVariable Long id){return service.obter(id);}
 @GetMapping("/conversas/{id}/mensagens") public List<ChatDTO.Mensagem> historico(@PathVariable Long id,@RequestParam(required=false) @Positive Long antes){return service.historico(id,antes);}
 @PostMapping("/conversas/{id}/mensagens") public ChatDTO.Mensagem enviar(@PathVariable Long id,@Valid @RequestBody ChatDTO.Enviar dto){return service.enviar(id,dto);}
 @PutMapping("/conversas/{id}/leitura") public ChatDTO.Conversa ler(@PathVariable Long id,@Valid @RequestBody ChatDTO.Ler dto){return service.ler(id,dto.ultimaMensagemId());}
}
