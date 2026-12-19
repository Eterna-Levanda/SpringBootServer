package and.learn.restclient.interceptor;

import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpRequest;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**Intercetta le chiamate in uscita dal microservizio per loggare la request e la response,
 * quest'ultima anche in caso di errore.
 * Per poter loggare la response, la chiamata http viene effettuata all'interno del metodo intercept
 * Per permettere al client di leggere la response, il metodo logResponse usa una copia della response,
 * copiandola dallo stream di input.
*/
@Service
@Log4j2
public class RestTemplateLoggerInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {

        logRequest(request, body);

        //esecuzione della chiamata REST
        ClientHttpResponse response = execution.execute(request, body);

        logResponse(response);
        return response;
    }

    private void logRequest(HttpRequest request, byte[] body) {
        final String bdy = new String(body, StandardCharsets.UTF_8);
        log.debug("===========================request begin================================================");
        log.debug("URI         : {}", request.getURI());
        log.debug("Method      : {}", request.getMethod());
        log.debug("Headers     : {}", request.getHeaders() );
        log.debug("Request body: {}", bdy);
        log.debug("===============================request end=========================================");
    }

    /**Logga la response facendo una copia del body, in modo da rendere la respose ancora leggibile per il client
     * che ha effettuato la chiamata, dato che la lettura consuma lo stream */
    private void logResponse(ClientHttpResponse response) throws IOException {
        //Il body è leggibile più volte solo perché il RestTemplate usa BufferingClientHttpRequestFactory (vedi ClientConfig)
        MediaType contentType = response.getHeaders().getContentType();
        Charset charset = (contentType != null && contentType.getCharset() != null) ? contentType.getCharset() : StandardCharsets.UTF_8;
        final String bdy = StreamUtils.copyToString(response.getBody(), charset);
        log.debug("============================response begin==========================================");
        log.debug("Status code  : {}", response.getStatusCode());
        log.debug("Status text  : {}", response.getStatusText());
        log.debug("Headers      : {}", response.getHeaders());
        log.debug("Response body: {}", bdy);
        log.debug("===============================response end=========================================");
    }
}
