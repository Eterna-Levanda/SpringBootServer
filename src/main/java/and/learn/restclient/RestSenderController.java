package and.learn.restclient;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;

import java.util.Map;

@RestController
@RequestMapping("/RestSender")
public class RestSenderController {

    @GetMapping
    public String sendRequestGet(
            @RequestParam String url,
            @RequestParam(required = false) Map<String, String> queryParams,
            @RequestHeader(required = false) Map<String, String> headers) {
        RestClient restSender = new RestClient(new RestTemplate());
        ResponseEntity<String> response = restSender.get(url, queryParams, headers, String.class);
        
        StringBuilder result = new StringBuilder();
        result.append("Status: ").append(response.getStatusCode()).append("\n");
        result.append("Headers: ").append(response.getHeaders()).append("\n");
        result.append("Body: ").append(response.getBody());
        return result.toString();
    }

    @PostMapping
    public String sendRequestPost(
            @RequestParam String url,
            @RequestParam(required = false) Map<String, String> queryParams,
            @RequestParam(required = false) String body,
            @RequestParam(required = false, defaultValue = "application/json") String contentType,
            @RequestHeader(required = false) Map<String, String> headers) {

        RestClient restSender = new RestClient(new RestTemplate());
        ResponseEntity<String> response = restSender.post(url, queryParams, body, contentType, headers, String.class);
        
        StringBuilder result = new StringBuilder();
        result.append("Status: ").append(response.getStatusCode()).append("\n");
        result.append("Headers: ").append(response.getHeaders()).append("\n");
        result.append("Body: ").append(response.getBody());
        return result.toString();
    }
}
