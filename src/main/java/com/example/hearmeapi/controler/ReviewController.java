package com.example.hearmeapi.controler;

import com.example.hearmeapi.dto.ProcessAudioRequest;
import com.example.hearmeapi.service.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication; // Para obtener el usuario
import org.springframework.security.core.userdetails.UserDetails; // Para el tipo de principal

import java.util.HashMap;
import java.util.Map;

@RestController // UNA SOLA VEZ, para la clase
@RequestMapping("/api/reviews") // UNA SOLA VEZ, para la clase
public class ReviewController { // UNA SOLA DECLARACIÓN DE CLASE

    // --- Campos (dentro de la clase) ---
    private final ReviewService reviewService;

    // --- Constructor (dentro de la clase) ---
    @Autowired
    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // --- Métodos de Endpoint (dentro de la clase) ---
    @PostMapping("/process-audio")
    public ResponseEntity<Map<String, Object>> processAudio(
            @RequestBody ProcessAudioRequest request,
            Authentication authentication) {

        String userIdFromToken = null;
        if (authentication != null && authentication.isAuthenticated()) {
            Object principal = authentication.getPrincipal();
            if (principal instanceof UserDetails) {
                userIdFromToken = ((UserDetails) principal).getUsername(); // Asume que username es UID
            } else if (principal instanceof String) {
                userIdFromToken = (String) principal;
            }
            System.out.println("Petición /process-audio recibida del usuario autenticado con UID: " + userIdFromToken);
        } else {
            System.err.println("ALERTA: Petición /process-audio sin autenticación válida (esto no debería pasar si el filtro de seguridad está activo).");
            // Normalmente el filtro de seguridad ya habría devuelto 401/403
        }

        System.out.println("Procesando audio para ReviewDocumentId: " + request.getReviewDocumentId());
        System.out.println("AudioStoragePath: " + request.getAudioStoragePath());
        System.out.println("LanguageCode (from request): " + request.getLanguageCode());

        if (request.getReviewDocumentId() == null || request.getReviewDocumentId().trim().isEmpty() ||
                request.getAudioStoragePath() == null || request.getAudioStoragePath().trim().isEmpty()) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("status", "error");
            errorResponse.put("message", "reviewDocumentId y audioStoragePath son obligatorios.");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        String langCode = (request.getLanguageCode() != null && !request.getLanguageCode().trim().isEmpty())
                ? request.getLanguageCode().trim() : "es-ES";

        Map<String, Object> responseBody = new HashMap<>();
        try {
            String transcription = reviewService.transcribeAudio(request.getAudioStoragePath(), langCode);

            if (transcription != null) {
                System.out.println("Audio transcrito, actualizando Firestore...");
                boolean firestoreUpdateSuccess = reviewService.updateReviewWithTranscription(
                        request.getReviewDocumentId(), transcription);

                if (firestoreUpdateSuccess) {
                    responseBody.put("status", "success");
                    responseBody.put("message", "Audio procesado y transcripción guardada.");
                    responseBody.put("transcription", transcription);
                    return ResponseEntity.ok(responseBody);
                } else {
                    responseBody.put("status", "error");
                    responseBody.put("message", "Audio transcrito pero hubo un error al guardar en Firestore.");
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(responseBody);
                }
            } else {
                responseBody.put("status", "error");
                responseBody.put("message", "No se pudo obtener la transcripción del audio (servicio devolvió null).");
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(responseBody);
            }
        } catch (Exception e) {
            System.err.println("Error en ReviewController /process-audio: " + e.getMessage());
            e.printStackTrace();
            responseBody.put("status", "error");
            responseBody.put("message", "Error interno del servidor durante el procesamiento: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(responseBody);
        }
    } // Fin del método processAudio

    // --- Endpoints para LIKES (Placeholders por ahora) ---
    @PostMapping("/{reviewId}/like")
    public ResponseEntity<Map<String, Object>> likeReview(
            @PathVariable String reviewId,
            Authentication authentication) {
        Map<String, Object> responseBody = new HashMap<>();
        if (authentication == null || !authentication.isAuthenticated()) { /* ... (error 401) ... */ return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(responseBody); }
        String userId = authentication.getName();
        System.out.println("Usuario UID: " + userId + " quiere dar like a la reseña: " + reviewId);
        // TODO: Llamar a reviewService.addLike(reviewId, userId);
        responseBody.put("status", "success"); responseBody.put("message", "Like añadido (TODO)."); return ResponseEntity.ok(responseBody);
    }

    @DeleteMapping("/{reviewId}/like")
    public ResponseEntity<Map<String, Object>> unlikeReview(
            @PathVariable String reviewId,
            Authentication authentication) {
        Map<String, Object> responseBody = new HashMap<>();
        if (authentication == null || !authentication.isAuthenticated()) { /* ... (error 401) ... */ return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(responseBody); }
        String userId = authentication.getName();
        System.out.println("Usuario UID: " + userId + " quiere quitar like a la reseña: " + reviewId);
        // TODO: Llamar a reviewService.removeLike(reviewId, userId);
        responseBody.put("status", "success"); responseBody.put("message", "Like quitado (TODO)."); return ResponseEntity.ok(responseBody);
    }
    // --- Fin Endpoints Likes ---

} // <-- ÚNICA LLAVE DE CIERRE para la clase ReviewController