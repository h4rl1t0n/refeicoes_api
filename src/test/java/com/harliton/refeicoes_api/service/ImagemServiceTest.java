package com.harliton.refeicoes_api.service;
import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class ImagemServiceTest {
    @TempDir Path pasta;
    private MockMultipartFile png(int width,int height) throws Exception {
        var bytes=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB),"png",bytes);
        return new MockMultipartFile("arquivo","foto.png","image/png",bytes.toByteArray());
    }
    @Test void normalizaParaJpegERedimensionaFotoGrande() throws Exception {
        var service=new ImagemService(pasta.toString());var nome=service.salvar(png(3200,100));
        assertTrue(nome.matches("[a-f0-9-]{36}\\.jpg"));
        var imagem=ImageIO.read(service.buscar(nome).toFile());assertEquals(1600,imagem.getWidth());assertEquals(50,imagem.getHeight());
        assertFalse(imagem.getColorModel().hasAlpha());
    }
    @Test void rejeitaConteudoInvalidoMesmoComNomeJpeg() {
        var service=new ImagemService(pasta.toString());
        var arquivo=new MockMultipartFile("arquivo","foto.jpg","image/jpeg","nao e imagem".getBytes());
        assertThrows(ResponseStatusException.class,()->service.salvar(arquivo));
    }
    @Test void rejeitaVazioEArquivoAcimaDoLimite() {
        var service=new ImagemService(pasta.toString());
        assertThrows(ResponseStatusException.class,()->service.salvar(new MockMultipartFile("arquivo",new byte[0])));
        assertThrows(ResponseStatusException.class,()->service.salvar(new MockMultipartFile("arquivo",new byte[8*1024*1024+1])));
    }
    @Test void nomesDeArquivosNaoPermitemSairDaPastaDeUploads() {
        var service=new ImagemService(pasta.toString());
        assertThrows(ResponseStatusException.class,()->service.buscar("../application.properties"));
        assertThrows(ResponseStatusException.class,()->service.buscar("12345678-1234-1234-1234-123456789abc.jpg"));
    }
}
