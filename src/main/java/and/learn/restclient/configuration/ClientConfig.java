package and.learn.restclient.configuration;

import and.learn.restclient.errorhandler.CustomErrorHandler;
import and.learn.restclient.interceptor.RestTemplateLoggerInterceptor;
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
                                        RestTemplateLoggerInterceptor restTemplateLoggerInterceptor,
                                        CustomErrorHandler customErrorHandler) {

        SimpleClientHttpRequestFactory simpleClientRequestFactory = new SimpleClientHttpRequestFactory();
        simpleClientRequestFactory.setConnectTimeout(2000);
        simpleClientRequestFactory.setReadTimeout(2000);

        return restTemplateBuilder
                //BufferingClientHttpRequestFactory mantiene in memoria il body della response:
                //così l'interceptor può leggerlo per loggarlo e il RestTemplate può rileggerlo dopo
                .requestFactory(() -> new BufferingClientHttpRequestFactory(simpleClientRequestFactory))
                //Aggiunta di un interceptor personalizzato per intercettare le chiamate in uscita e loggare request e response
                .additionalInterceptors(restTemplateLoggerInterceptor)
                //error handler per la gestione degli errori ricevuti dal server chiamato
                .errorHandler(customErrorHandler)
                .build();
    }
}
