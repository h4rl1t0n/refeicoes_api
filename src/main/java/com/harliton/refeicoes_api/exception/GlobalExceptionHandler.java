package com.harliton.refeicoes_api.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Captura exceções e retorna o JSON de erro correto
@RestControllerAdvice
public class GlobalExceptionHandler {

     @ExceptionHandler(ResourceNotFoundException.class)
     public ResponseEntity<String> handleResourceNotFound(ResourceNotFoundException ex) {
          // Retorna 404 Not Found
          return new ResponseEntity<>(ex.getMessage(), HttpStatus.NOT_FOUND);
     }

     @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
     public ResponseEntity<java.util.Map<String, String>> handleStatus(org.springframework.web.server.ResponseStatusException ex) {
          return ResponseEntity.status(ex.getStatusCode()).body(java.util.Map.of("message", ex.getReason() == null ? "Requisicao invalida" : ex.getReason()));
     }

     @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
     public ResponseEntity<java.util.Map<String, String>> handleValidation(org.springframework.web.bind.MethodArgumentNotValidException ex) {
          String message = ex.getBindingResult().getFieldErrors().stream()
                    .map(error -> error.getField() + ": " + error.getDefaultMessage()).collect(java.util.stream.Collectors.joining("; "));
          return ResponseEntity.badRequest().body(java.util.Map.of("message", message));
     }
     @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
     public ResponseEntity<java.util.Map<String,String>> handleConflict(org.springframework.dao.DataIntegrityViolationException ex) {
          return ResponseEntity.status(409).body(java.util.Map.of("message","Este registro ja existe ou esta em uso. Atualize e tente novamente."));
     }
     @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
     public ResponseEntity<java.util.Map<String,String>> handleUpload(org.springframework.web.multipart.MaxUploadSizeExceededException ex) {
          return ResponseEntity.status(413).body(java.util.Map.of("message","Escolha uma imagem de ate 8 MB."));
     }
}
