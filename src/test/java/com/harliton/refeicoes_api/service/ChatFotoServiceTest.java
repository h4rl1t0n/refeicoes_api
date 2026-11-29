package com.harliton.refeicoes_api.service;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.*;

class ChatFotoServiceTest {
 @TempDir Path pasta;
 private String salvar(ChatFotoService service) throws Exception {
  var bytes=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(4,4,BufferedImage.TYPE_INT_RGB),"png",bytes);
  return service.salvar(new MockMultipartFile("arquivo","foto.png","image/png",bytes.toByteArray()));
 }
 @Test void rollbackRemoveArquivoParaNaoDeixarFotosOrfas() throws Exception {
  var service=new ChatFotoService(pasta.toString());
  TransactionSynchronizationManager.initSynchronization();
  try {
   var nome=salvar(service);assertTrue(Files.exists(service.buscar(nome)));
   for(var callback:TransactionSynchronizationManager.getSynchronizations())callback.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
   try(var arquivos=Files.list(pasta)){assertEquals(0,arquivos.count());}
  } finally {TransactionSynchronizationManager.clearSynchronization();}
 }
 @Test void commitPreservaArquivoPrivado() throws Exception {
  var service=new ChatFotoService(pasta.toString());
  TransactionSynchronizationManager.initSynchronization();
  try {
   var nome=salvar(service);
   for(var callback:TransactionSynchronizationManager.getSynchronizations())callback.afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
   assertTrue(Files.exists(service.buscar(nome)));
  } finally {TransactionSynchronizationManager.clearSynchronization();}
 }
}
