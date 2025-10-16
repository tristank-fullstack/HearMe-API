package com.example.hearmeapi.service;

import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.cloud.FirestoreClient;
import com.google.firebase.cloud.StorageClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.cloud.speech.v1.*;
import com.google.cloud.storage.Blob;
import com.google.protobuf.ByteString;

import java.io.File; // Para archivos temporales
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files; // Para leer bytes del archivo convertido
import java.util.List;
import java.util.UUID; // Para nombres de archivo únicos
import java.util.concurrent.ExecutionException;
import java.util.HashMap;
import java.util.Map;

// Imports para JAVE2
import ws.schild.jave.Encoder;
import ws.schild.jave.EncoderException;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;

@Service
public class ReviewService {

    private final Firestore dbFirestore;
    private final StorageClient storageClient;

    @Autowired
    public ReviewService(FirebaseApp firebaseApp) {
        this.dbFirestore = FirestoreClient.getFirestore(firebaseApp);
        this.storageClient = StorageClient.getInstance(firebaseApp);
        System.out.println("ReviewService: Instancias de Firestore y Storage obtenidas.");
    }

    // Método de conversión (se queda igual que antes)
    private byte[] convertAudioWithJave(byte[] originalAudioBytes, String originalFileName) throws IOException, EncoderException {
        // ... (código de convertAudioWithJave igual que te pasé antes) ...
        System.out.println("Iniciando conversión de audio con JAVE2 para: " + originalFileName);
        String originalPrefix = "original_" + UUID.randomUUID().toString().substring(0, Math.min(10, UUID.randomUUID().toString().length()));
        String originalSuffix = "." + getFileExtension(originalFileName);
        File tempOriginalFile = File.createTempFile(originalPrefix, originalSuffix);
        String convertedPrefix = "converted_" + UUID.randomUUID().toString().substring(0, Math.min(10, UUID.randomUUID().toString().length()));
        File tempConvertedFile = File.createTempFile(convertedPrefix, ".wav");
        try (FileOutputStream fos = new FileOutputStream(tempOriginalFile)) { fos.write(originalAudioBytes); }
        System.out.println("Archivo original temporal creado: " + tempOriginalFile.getAbsolutePath());
        System.out.println("Archivo convertido temporal (destino): " + tempConvertedFile.getAbsolutePath());
        AudioAttributes audio = new AudioAttributes();
        audio.setCodec("pcm_s16le"); audio.setBitRate(256000); audio.setChannels(1); audio.setSamplingRate(16000);
        EncodingAttributes attrs = new EncodingAttributes();
        attrs.setOutputFormat("wav"); attrs.setAudioAttributes(audio);
        byte[] convertedBytes = null;
        try {
            Encoder encoder = new Encoder();
            System.out.println("JAVE2 Encoder creado. Intentando codificar...");
            encoder.encode(new MultimediaObject(tempOriginalFile), tempConvertedFile, attrs);
            System.out.println("Audio convertido exitosamente con JAVE2 a: " + tempConvertedFile.getAbsolutePath());
            convertedBytes = Files.readAllBytes(tempConvertedFile.toPath());
        } finally {
            if (tempOriginalFile.exists() && !tempOriginalFile.delete()) { System.err.println("No se pudo borrar el archivo temporal original: " + tempOriginalFile.getAbsolutePath()); }
            if (tempConvertedFile.exists() && !tempConvertedFile.delete()) { System.err.println("No se pudo borrar el archivo temporal convertido: " + tempConvertedFile.getAbsolutePath()); }
        }
        return convertedBytes;
    }

    // Helper para extensión (se queda igual)
    private String getFileExtension(String fileName) {
        if (fileName == null || fileName.lastIndexOf('.') == -1) { return ""; }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
    }


    // --- MÉTODO transcribeAudio (MODIFICADO para aceptar languageCode) ---
    public String transcribeAudio(String audioStoragePath, String languageCode) throws IOException, InterruptedException, ExecutionException {
        System.out.println("Iniciando transcripción para: " + audioStoragePath + " con idioma: " + languageCode);
        String bucketName = storageClient.bucket().getName();
        Blob blob = storageClient.bucket(bucketName).get(audioStoragePath);

        if (blob == null || !blob.exists()) {
            throw new IOException("Archivo de audio no encontrado en Storage: " + audioStoragePath);
        }

        byte[] originalAudioBytes = blob.getContent();
        System.out.println("Audio original descargado de Storage, tamaño: " + originalAudioBytes.length + " bytes. Nombre: " + blob.getName());

        byte[] audioBytesToTranscribe;
        RecognitionConfig.Builder configBuilder = RecognitionConfig.newBuilder()
                // --- ¡CAMBIO AQUÍ! Usa el parámetro languageCode ---
                .setLanguageCode(languageCode)
                // --- FIN CAMBIO ---
                .setEnableAutomaticPunctuation(true); // Buena idea mantenerla

        try {
            audioBytesToTranscribe = convertAudioWithJave(originalAudioBytes, blob.getName());
            System.out.println("Audio convertido con JAVE2. Usando LINEAR16 y 16000Hz para Speech-to-Text.");
            configBuilder.setEncoding(RecognitionConfig.AudioEncoding.LINEAR16);
            configBuilder.setSampleRateHertz(16000);
        } catch (Exception e) {
            System.err.println("FALLO la conversión con JAVE2, intentando con el audio original y ENCODING_UNSPECIFIED. Error: " + e.getMessage());
            e.printStackTrace();
            audioBytesToTranscribe = originalAudioBytes;
            configBuilder.setEncoding(RecognitionConfig.AudioEncoding.ENCODING_UNSPECIFIED);
        }

        try (SpeechClient speechClient = createSpeechClientWithCredentials()) { // Método helper para credenciales
            System.out.println("Cliente Speech-to-Text creado.");
            // --- RecognitionConfig AHORA SE CONSTRUYE AQUÍ ---
            RecognitionConfig config = configBuilder.build();
            // --- FIN ---
            RecognitionAudio audio = RecognitionAudio.newBuilder().setContent(ByteString.copyFrom(audioBytesToTranscribe)).build();

            System.out.println("Enviando audio (posiblemente convertido) a Speech-to-Text API con config: " + config.toString());
            RecognizeResponse response = speechClient.recognize(config, audio);
            List<SpeechRecognitionResult> results = response.getResultsList();

            if (results.isEmpty()) {
                System.out.println("WARN: Speech-to-Text no devolvió resultados para el audio: " + audioStoragePath);
                return ""; // Devuelve string vacío si no hay resultados
            }

            StringBuilder transcription = new StringBuilder();
            for (SpeechRecognitionResult result : results) {
                SpeechRecognitionAlternative alternative = result.getAlternativesList().get(0);
                transcription.append(alternative.getTranscript()).append(" ");
            }
            String finalTranscription = transcription.toString().trim();
            System.out.println("Transcripción final: " + finalTranscription);
            return finalTranscription;

        } catch (Exception e) {
            System.err.println("Error durante la llamada a Speech-to-Text API: " + e.getMessage());
            e.printStackTrace();
            throw new IOException("Fallo en la transcripción (API call): " + e.getMessage(), e);
        }
    }
    // --- FIN MÉTODO transcribeAudio MODIFICADO ---

    // Método Helper para crear SpeechClient (se queda igual)
    private SpeechClient createSpeechClientWithCredentials() throws IOException {
        InputStream serviceAccountStream = new ClassPathResource("firebase-service-account-key.json").getInputStream();
        GoogleCredentials credentials = GoogleCredentials.fromStream(serviceAccountStream);
        SpeechSettings speechSettings = SpeechSettings.newBuilder()
                .setCredentialsProvider(FixedCredentialsProvider.create(credentials))
                .build();
        return SpeechClient.create(speechSettings);
    }
    // --- Fin Método Helper ---

    // --- updateReviewWithTranscription (sin cambios) ---
    public boolean updateReviewWithTranscription(String reviewDocumentId, String transcription) {
        // ... (código igual que antes)
        if (reviewDocumentId == null || reviewDocumentId.trim().isEmpty()) return false;
        System.out.println("Actualizando Firestore para " + reviewDocumentId + " con transcripción.");
        try {
            Map<String, Object> updateData = new HashMap<>();
            updateData.put("transcription", transcription);
            updateData.put("transcriptionStatus", "completed");
            dbFirestore.collection("audioReviews").document(reviewDocumentId)
                    .update(updateData)
                    .get();
            System.out.println("Firestore actualizado con transcripción para " + reviewDocumentId);
            return true;
        } catch (Exception e) {
            System.err.println("Error al actualizar Firestore con transcripción para " + reviewDocumentId + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
}