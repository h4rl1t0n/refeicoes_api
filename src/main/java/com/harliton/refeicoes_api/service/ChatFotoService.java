package com.harliton.refeicoes_api.service;

import java.nio.file.*;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.support.*;

@Service
public class ChatFotoService {
 private final ImagemService imagens;
 public ChatFotoService(@Value("${app.chat.fotos.pasta:./uploads/chat}") String pasta) {imagens=new ImagemService(pasta);}
 public String salvar(MultipartFile arquivo) {
  String nome=imagens.salvar(arquivo);
  if(TransactionSynchronizationManager.isSynchronizationActive()) {
   TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
    @Override public void afterCompletion(int status) {if(status!=STATUS_COMMITTED) remover(nome);}
   });
  }
  return nome;
 }
 public Path buscar(String nome){return imagens.buscar(nome);}
 public void remover(String nome){try{Files.deleteIfExists(imagens.buscar(nome));}catch(IOException|RuntimeException ignored){}}
}
