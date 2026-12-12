package and.learn.restclient.errorhandler;

import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.DefaultResponseErrorHandler;

import java.io.IOException;
import java.net.URI;

/**
 * Gestione degli errori ricevuti in fase di chiamata http verso l'esterno usando RestTemplate.
 * Gestisce solo le risposte ricevute dal server, non errori di comunicazione
 * come ad esempio: timeout, connection refused o DNS.
 * Per gli errori di comunicazione viene sollevata una ResourceAccessException
 * che non viene intercettata da questa classe.
 * */
@Log4j2
@Component
public class CustomErrorHandler extends DefaultResponseErrorHandler {

    @Override
    public void handleError(
            URI url,
            HttpMethod method,
            ClientHttpResponse response) throws IOException {

        HttpStatusCode status = response.getStatusCode();
        log.error("La chiamata a " + method.name() + " " + url + " ha dato errore con status code " + status.value());


      /*
        Altra ipotesi implementativa: catturare gli errori e lanciare eccezioni custom
        if (status.value() == 404) {
            throw new ExternalResourceNotFoundException("Risorsa non trovata");
        }

        if (status.is5xxServerError()) {
            throw new ExternalServiceException("Errore del servizio esterno");
        }*/


        /*E' sempre consigliato richiamare il metodo handleError della super classe DefaultResponseErrorHandler
         perchè esegue alcune azioni fondamentali:
         1. Legge lo status HTTP.
         2. Distingue gli errori 4xx dagli errori 5xx.
         3. Genera un'eccezione specifica:
             - HttpClientErrorException per gli errori 4xx.
             - HttpServerErrorException per gli errori 5xx.
         4. Conserva informazioni utili, come status, header e body della risposta.*/
        super.handleError(url, method, response);
    }
}
