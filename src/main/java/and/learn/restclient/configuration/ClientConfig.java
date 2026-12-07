package and.learn.restclient.configuration;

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
    * Il bean si chiama restTemplatePersonalizzato.*/
    @Bean(name = "restTemplatePersonalizzato")
    public RestTemplate getRestTemplate(RestTemplateBuilder restTemplateBuilder) {

        return restTemplateBuilder
                //BufferingClientHttpRequestFactory mantiene in memoria il body della response:
                //così l'interceptor può leggerlo per loggarlo e il RestTemplate può rileggerlo dopo
                .requestFactory(() -> new BufferingClientHttpRequestFactory(new SimpleClientHttpRequestFactory()))
                //Aggiunta dell'interceptor istanziato all'interno al MS per loggare le chiamate verso l'esterno: request e response
                .additionalInterceptors(new LoggingRequestInterceptor())
                .build();
    }
}
