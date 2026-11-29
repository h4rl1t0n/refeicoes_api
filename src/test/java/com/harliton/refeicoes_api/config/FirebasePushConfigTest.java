package com.harliton.refeicoes_api.config;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;

class FirebasePushConfigTest {
    @Test void padraoNaoExigeCredencialNemInicializaFirebase() {
        try (var context = new AnnotationConfigApplicationContext(FirebasePushConfig.class)) {
            assertTrue(context.getBeansOfType(FirebaseApp.class).isEmpty());
            assertTrue(context.getBeansOfType(FirebaseMessaging.class).isEmpty());
            assertNotNull(context.getBean("pushExecutor"));
        }
    }
}
