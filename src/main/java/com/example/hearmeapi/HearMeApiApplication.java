package com.example.hearmeapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import org.springframework.boot.CommandLineRunner;
import com.google.firebase.FirebaseApp;

import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;

@SpringBootApplication
public class HearMeApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(HearMeApiApplication.class, args);
    }

    @Bean
    public FirebaseApp initializeFirebaseApp() throws IOException { // Nota el cambio en la firma
        if (FirebaseApp.getApps().isEmpty()) {
            System.out.println("Inicializando Firebase Admin SDK...");
            InputStream serviceAccount = new ClassPathResource("firebase-service-account-key.json").getInputStream();

            FirebaseOptions options = FirebaseOptions.builder() // Puedes usar options directo
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .setStorageBucket("hearme-28202.firebasestorage.app") // Tu nombre de bucket
                    .build();

            FirebaseApp.initializeApp(options);
            System.out.println("Firebase Admin SDK inicializado correctamente.");
            return FirebaseApp.getInstance(); // Devuelve la instancia
        } else {
            System.out.println("Firebase Admin SDK ya estaba inicializado. Obteniendo instancia existente.");
            return FirebaseApp.getInstance(); // Devuelve la instancia existente
        }
    }
}