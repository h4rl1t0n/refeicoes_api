package com.harliton.refeicoes_api.controller;
import java.util.List;
import java.util.UUID;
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
 @PostMapping(value="/conversas/{id}/fotos",consumes="multipart/form-data")
 public ChatDTO.Mensagem foto(@PathVariable Long id,@RequestParam UUID clienteId,
  @RequestParam(required=false) @Size(max=4000) String texto,@RequestParam(required=false) @Positive Long respostaId,
  @RequestParam org.springframework.web.multipart.MultipartFile arquivo){return service.enviarFoto(id,new ChatDTO.Enviar(clienteId,texto,null,respostaId),arquivo);}
 @GetMapping("/conversas/{id}/mensagens/{mensagem}/foto")
 public org.springframework.http.ResponseEntity<org.springframework.core.io.Resource> foto(@PathVariable Long id,@PathVariable Long mensagem){
  return org.springframework.http.ResponseEntity.ok().contentType(org.springframework.http.MediaType.IMAGE_JPEG)
   .cacheControl(org.springframework.http.CacheControl.noStore()).header("X-Content-Type-Options","nosniff")
   .body(new org.springframework.core.io.FileSystemResource(service.foto(id,mensagem)));
 }
 @PutMapping("/conversas/{id}/preferencias") public ChatDTO.Conversa preferencias(@PathVariable Long id,@Valid @RequestBody ChatDTO.Preferencias dto){return service.preferencias(id,dto.silenciada());}
 @PutMapping("/conversas/{id}/leitura") public ChatDTO.Conversa ler(@PathVariable Long id,@Valid @RequestBody ChatDTO.Ler dto){return service.ler(id,dto.ultimaMensagemId());}
}
