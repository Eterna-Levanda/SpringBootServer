package and.learn.restclient.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Rappresenta la richiesta da inoltrare tramite il RestClient:
 * contiene il body (stringa raw), gli header e i query param da aggiungere.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Request {

    @JsonProperty("body")
    private String body;

    @JsonProperty("header")
    private Map<String, String> header;

    @JsonProperty("queryParam")
    private Map<String, String> queryParam;

    @JsonProperty(value = "contentType")
    private String contentType = "application/json";
}
