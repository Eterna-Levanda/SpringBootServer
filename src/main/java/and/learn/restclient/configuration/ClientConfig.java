package and.learn.restclient.configuration;

import and.learn.restclient.errorhandler.CustomErrorHandler;
import and.learn.restclient.interceptor.LoggingRequestInterceptor;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class ClientConfig {

    /*Metodo che crea e restituisce un bean di tipo RestTemplate.
    * Il bean si chiama restTemplatePersonalizzato.    *
    * Per creare il bean vengono iniettati nel metodo altri bean,
    * ma quei bean avrebbero potuto essere dichiarati come variabili di istanza
    * annotate con Autowired */
    @Bean(name = "restTemplatePersonalizzato")
    public RestTemplate getRestTemplate(RestTemplateBuilder restTemplateBuilder,
                                        LoggingRequestInterceptor loggingRequestInterceptor,
                                        CustomErrorHandler customErrorHandler) {

        return restTemplateBuilder
                //BufferingClientHttpRequestFactory mantiene in memoria il body della response:
                //così l'interceptor può leggerlo per loggarlo e il RestTemplate può rileggerlo dopo
                .requestFactory(() -> new BufferingClientHttpRequestFactory(new SimpleClientHttpRequestFactory()))
                //Aggiunta di un interceptor personalizzato per intercettare le chiamate in uscita e loggare request e response
                .additionalInterceptors(loggingRequestInterceptor)
                //error handler per la gestione degli errori ricevuti dal server chiamato
                .errorHandler(customErrorHandler)
                .build();
    }
}
