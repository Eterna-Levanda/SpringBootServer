package and.learn.exceptionhandler;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.RestClientException;

@ControllerAdvice
public class ExceptionsHandler {

    /*Questo catturatore non verrà mai richiamato se l'eccezione è lanciata dal Controller perchè in quella classe ce n'è già uno definito */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body("Errore catturato all'interno della classe ExceptionsHandler, metodo handleIllegalArgument. Dettaglio errore: " + ex.toString());  // HTTP 400
    }

    @ExceptionHandler(NullPointerException.class)
    public ResponseEntity<String> handleNullPointerException(NullPointerException ex) {
        return ResponseEntity.internalServerError().body("Errore catturato all'interno della classe ExceptionsHandler, metodo NullPointerException. Dettaglio errore: " + ex.toString());  // HTTP 500
    }

    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<String> handleResponseStatusException(RestClientException ex) {
        return ResponseEntity.internalServerError().body("Errore durante chiamata a servizio esterno. Dettaglio errore: " + ex.toString());  // HTTP 500
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleException(Exception ex) {
        return ResponseEntity.internalServerError().body("Errore generico catturato all'interno della classe ExceptionsHandler, metodo handleException. Dettaglio errore: " + ex.toString());  // HTTP 500
    }
}
