package com.harliton.refeicoes_api.service;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
@Service
public class ImagemService {
 private final Path pasta;
 public ImagemService(@Value("${app.imagens.pasta:./uploads/imagens}") String pasta) {this.pasta=Path.of(pasta).toAbsolutePath().normalize();}
 public String salvar(MultipartFile arquivo) {
  if(arquivo.isEmpty()||arquivo.getSize()>8*1024*1024) throw invalida("Escolha uma imagem de ate 8 MB.");
  try(var stream=ImageIO.createImageInputStream(arquivo.getInputStream())) {
   var readers=ImageIO.getImageReaders(stream);
   if(!readers.hasNext()) throw invalida("Formato de imagem nao suportado. Use JPEG ou PNG.");
   var reader=readers.next();
   BufferedImage original;
   try {
    reader.setInput(stream,true,true);
    String formato=reader.getFormatName();
    if(!formato.equalsIgnoreCase("JPEG")&&!formato.equalsIgnoreCase("PNG")) throw invalida("Use uma foto JPEG ou PNG.");
    int width=reader.getWidth(0),height=reader.getHeight(0);
    if(width<=0||height<=0||(long)width*height>20000000) throw invalida("A imagem deve ter no maximo 20 megapixels.");
    original=reader.read(0);
   } finally {reader.dispose();}
   double escala=Math.min(1,1600d/Math.max(original.getWidth(),original.getHeight()));
   BufferedImage destino=new BufferedImage(Math.max(1,(int)(original.getWidth()*escala)),Math.max(1,(int)(original.getHeight()*escala)),BufferedImage.TYPE_INT_RGB);
   Graphics2D g=destino.createGraphics();
   try {g.setColor(Color.WHITE);g.fillRect(0,0,destino.getWidth(),destino.getHeight());g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);g.drawImage(original,0,0,destino.getWidth(),destino.getHeight(),null);} finally {g.dispose();}
   Files.createDirectories(pasta);
   String nome=UUID.randomUUID()+".jpg";
   Path temporario=Files.createTempFile(pasta,"foto-",".tmp");
   try {
    if(!ImageIO.write(destino,"jpg",temporario.toFile())) throw new IOException("Codificador indisponivel");
    Files.move(temporario,pasta.resolve(nome));
   } finally {Files.deleteIfExists(temporario);}
   return nome;
  } catch(ResponseStatusException ex) {throw ex;}
  catch(IOException|IllegalArgumentException ex) {throw invalida("Nao foi possivel processar a imagem. Escolha outra foto.");}
 }
 public Path buscar(String nome) {
  if(!nome.matches("[a-f0-9-]{36}\\.jpg")) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  Path arquivo=pasta.resolve(nome).normalize();
  if(!arquivo.startsWith(pasta)||!Files.isRegularFile(arquivo)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  return arquivo;
 }
 private ResponseStatusException invalida(String mensagem) {return new ResponseStatusException(HttpStatus.BAD_REQUEST,mensagem);}
}
