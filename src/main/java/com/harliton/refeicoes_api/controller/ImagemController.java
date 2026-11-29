package com.harliton.refeicoes_api.controller;
import java.util.Map;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import com.harliton.refeicoes_api.service.ImagemService;
import lombok.RequiredArgsConstructor;
@RestController @RequestMapping("/api/imagens") @RequiredArgsConstructor
public class ImagemController {
 private final ImagemService service;
 @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED)
 public Map<String,String> enviar(@RequestParam("arquivo") MultipartFile arquivo) {
  String nome=service.salvar(arquivo);
  String url=ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{nome}").buildAndExpand(nome).toUriString();
  return Map.of("url",url);
 }
 @GetMapping("/{nome}") public ResponseEntity<Resource> foto(@PathVariable String nome) {
  return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).header("X-Content-Type-Options","nosniff")
    .cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(7))).body(new FileSystemResource(service.buscar(nome)));
 }
}
