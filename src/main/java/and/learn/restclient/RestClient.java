package and.learn.restclient;

import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * Client REST generico per l'invio di richieste HTTP utilizzando RestTemplate di Spring.
 * Supporta POST con body JSON e header personalizzati, e GET con header.
 *
 * Gerarchia delle eccezioni gestite:
 *  RestClientException
 *   ├─ RestClientResponseException        → il server ha risposto
 *   │   ├─ HttpClientErrorException        (4xx)
 *   │   ├─ HttpServerErrorException        (5xx)
 *   │   └─ UnknownHttpStatusCodeException  (status non standard)
 *   ├─ ResourceAccessException            → nessuna risposta: timeout, connection refused, DNS
 *   └─ UnknownContentTypeException ecc.   → risposta ricevuta ma non convertibile
 */
@Log4j2
@Service
public class RestClient {


    /*Questo RestTemplate è il Bean creato e definito nel ClientConfig
     e possiede un interceptor per loggare le chiamate effettuate
   */
    private final RestTemplate restTemplate;

    /**
     * Crea un nuovo RestClient con il RestTemplate fornito.
     *
     * @param restTemplate il RestTemplate di Spring da utilizzare per le richieste HTTP
     */
    public RestClient(@Qualifier("restTemplatePersonalizzato") RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Invia una richiesta POST con body raw (stringa), query parameters e header personalizzati.
     * Utile per inviare payload molto lunghi come XML, testo piano, o JSON non serializzato.
     *
     * @param url l'URL di destinazione
     * @param queryParams i parametri query da aggiungere all'URL
     * @param body il body raw della richiesta come stringa
     * @param contentType il content type del body (es. "application/xml", "text/plain", "application/json")
     * @param headers la mappa degli header aggiuntivi da includere
     * @param responseType il tipo di risposta atteso
     * @param <R> il tipo del body della risposta
     * @return l'entità di risposta contenente il body e lo status
     */
    public <R> ResponseEntity<R> post(String url, Map<String, String> queryParams, String body, String contentType, Map<String, String> headers, Class<R> responseType) {
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.setContentType(MediaType.parseMediaType(contentType));
        if (headers != null) {
            headers.forEach(httpHeaders::set);
        }

        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromHttpUrl(url);
        if (queryParams != null) {
            queryParams.forEach(uriBuilder::queryParam);
        }

        HttpEntity<String> requestEntity = new HttpEntity<>(body, httpHeaders);
        return executeCall(HttpMethod.POST, uriBuilder.toUriString(), requestEntity, responseType);
    }


    /**
     * Invia una richiesta GET con header personalizzati e query parameters.
     *
     * @param url l'URL di destinazione
     * @param queryParams i parametri query da aggiungere all'URL
     * @param headers la mappa degli header da aggiungere alla richiesta
     * @param responseType il tipo di risposta atteso
     * @param <R> il tipo del body della risposta
     * @return l'entità di risposta contenente il body e lo status
     */
    public <R> ResponseEntity<R> get(String url, Map<String, String> queryParams, Map<String, String> headers, Class<R> responseType) {
        HttpHeaders httpHeaders = new HttpHeaders();
        if (headers != null) {
            headers.forEach(httpHeaders::set);
        }

        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString(url);
        if (queryParams != null) {
            queryParams.forEach(uriBuilder::queryParam);
        }

        HttpEntity<Void> requestEntity = new HttpEntity<>(httpHeaders);

        return executeCall(HttpMethod.GET, uriBuilder.toUriString(), requestEntity, responseType);
    }

    /**
     * Punto unico di esecuzione delle chiamate HTTP e di gestione degli errori,
     * usato da tutti i metodi pubblici (get, post, ...).
     *
     * @param method il metodo HTTP della chiamata
     * @param url l'URL completo (query parameters inclusi)
     * @param requestEntity header e body da inviare
     * @param responseType il tipo di risposta atteso
     * @param <R> il tipo del body della risposta
     * @return la risposta del server; per errori HTTP 4xx/5xx viene restituita la risposta d'errore stessa
     * @throws ResponseStatusException 504 in caso di timeout, 502 per altri errori di comunicazione o di conversione
     */
    private <R> ResponseEntity<R> executeCall(HttpMethod method, String url, HttpEntity<?> requestEntity, Class<R> responseType) {
        try {
            return restTemplate.exchange(url, method, requestEntity, responseType);
        } catch (RestClientResponseException e) {
            /* Il server remoto ha risposto con un errore HTTP (4xx/5xx, oppure uno status sconosciuto).
               E' comunque una risposta valida del server: la restituiamo al chiamante com'è
               (status, header e body), così può decidere cosa farne.
               Il log dell'errore è già stato scritto dal CustomErrorHandler. */
            return ResponseEntity
                    .status(e.getStatusCode())
                    .headers(e.getResponseHeaders())
                    .body(e.getResponseBodyAs(responseType));

        } catch (ResourceAccessException e) {
            // Errore di comunicazione: nessuna risposta ricevuta (timeout, connection refused, DNS...).
            log.error("Errore di comunicazione nella chiamata " + method + " verso " + url + ": " + e.getMessage());
            throw e;

        } catch (RestClientException e) {
            /* Qualsiasi altro errore del client, ad esempio una risposta ricevuta ma
               non convertibile nel tipo atteso (UnknownContentTypeException).
               NB: RestClientException è la superclasse delle altre 2 eccezioni qui gestite
            */
            log.error("Errore nella " + method + " verso " + url + ": " + e.getMessage());
            throw e;
        }
    }
}
