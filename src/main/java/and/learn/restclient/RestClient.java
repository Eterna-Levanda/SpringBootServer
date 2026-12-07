package and.learn.restclient;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * Client REST generico per l'invio di richieste HTTP utilizzando RestTemplate di Spring.
 * Supporta POST con body JSON e header personalizzati, e GET con header.
 */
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
        return restTemplate.exchange(uriBuilder.toUriString(), HttpMethod.POST, requestEntity, responseType);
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
        return restTemplate.exchange(uriBuilder.toUriString(), HttpMethod.GET, requestEntity, responseType);
    }
}