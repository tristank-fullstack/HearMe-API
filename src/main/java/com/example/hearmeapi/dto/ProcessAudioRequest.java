package com.example.hearmeapi.dto;

public class ProcessAudioRequest {
    private String reviewDocumentId; // ID del documento de la reseña en Firestore
    private String audioStoragePath; // Ruta al archivo en Firebase Storage
    private String languageCode;

    // Constructor vacío necesario para la deserialización de Jackson/Spring
    public ProcessAudioRequest() {
    }

    public ProcessAudioRequest(String reviewDocumentId, String audioStoragePath) {
        this.reviewDocumentId = reviewDocumentId;
        this.audioStoragePath = audioStoragePath;
    }
    public String getLanguageCode() { return languageCode; }
    public void setLanguageCode(String languageCode) { this.languageCode = languageCode; }


    // Getters y Setters (puedes generarlos con IntelliJ Alt+Insert o usar Lombok)
    public String getReviewDocumentId() {
        return reviewDocumentId;
    }

    public void setReviewDocumentId(String reviewDocumentId) {
        this.reviewDocumentId = reviewDocumentId;
    }

    public String getAudioStoragePath() {
        return audioStoragePath;
    }

    public void setAudioStoragePath(String audioStoragePath) {
        this.audioStoragePath = audioStoragePath;
    }

}