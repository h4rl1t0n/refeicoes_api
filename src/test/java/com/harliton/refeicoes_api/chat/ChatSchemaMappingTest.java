package com.harliton.refeicoes_api.chat;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import jakarta.persistence.Column;
import org.hibernate.boot.model.naming.Identifier;
import org.hibernate.boot.model.naming.PhysicalNamingStrategySnakeCaseImpl;
import org.junit.jupiter.api.Test;
import com.harliton.refeicoes_api.model.ChatConversa;

class ChatSchemaMappingTest {
    @Test
    void colunasDaConversaCorrespondemAoContratoSql() throws Exception {
        var naming = new PhysicalNamingStrategySnakeCaseImpl();
        for (var coluna : Map.of(
            "usuarioAId", "usuario_a_id", "usuarioBId", "usuario_b_id",
            "ultimaLidaA", "ultima_lida_a", "ultimaLidaB", "ultima_lida_b").entrySet()) {
            var campo = ChatConversa.class.getDeclaredField(coluna.getKey());
            var anotacao = campo.getAnnotation(Column.class);
            String logico = anotacao == null || anotacao.name().isEmpty() ? campo.getName() : anotacao.name();
            assertEquals(coluna.getValue(), naming.toPhysicalColumnName(Identifier.toIdentifier(logico), null).getText(),
                "O Hibernate deve gravar na mesma coluna criada pela migracao: " + campo.getName());
        }
    }
}
