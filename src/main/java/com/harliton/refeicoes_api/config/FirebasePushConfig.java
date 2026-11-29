package com.harliton.refeicoes_api.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;

@Configuration
public class FirebasePushConfig {
    @Bean(destroyMethod = "delete")
    @ConditionalOnProperty(name = "app.push.enabled", havingValue = "true")
    FirebaseApp firebasePushApp(@Value("${app.push.credentials:}") String arquivo,
        @Value("${app.push.project-id:}") String projeto) throws IOException {
        GoogleCredentials credenciais;
        if (arquivo.isBlank()) {
            credenciais = GoogleCredentials.getApplicationDefault();
        } else {
            try (var stream = Files.newInputStream(Path.of(arquivo))) {
                credenciais = GoogleCredentials.fromStream(stream);
            }
        }
        var options = FirebaseOptions.builder().setCredentials(credenciais)
            .setConnectTimeout(10000).setReadTimeout(10000);
        if (!projeto.isBlank()) options.setProjectId(projeto);
        return FirebaseApp.initializeApp(options.build(), "refeicoes-push");
    }

    @Bean
    @ConditionalOnProperty(name = "app.push.enabled", havingValue = "true")
    FirebaseMessaging firebasePushMessaging(FirebaseApp firebasePushApp) {
        return FirebaseMessaging.getInstance(firebasePushApp);
    }

    @Bean(name = "pushExecutor", destroyMethod = "shutdown")
    ExecutorService pushExecutor() {
        return new ThreadPoolExecutor(2, 2, 0L, TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(100), runnable -> {
                var thread = new Thread(runnable, "firebase-push");
                thread.setDaemon(true);
                return thread;
            }, new ThreadPoolExecutor.AbortPolicy());
    }
}
