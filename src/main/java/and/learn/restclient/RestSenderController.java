package and.learn.restclient;

import and.learn.restclient.request.Request;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/RestSender")
public class RestSenderController {

    @Autowired
    private RestClient restClient;

    /** Per richiamarla
      http://localhost:8080/RestSender?url=http://localhost:8080
     * */
    @GetMapping
    public String sendRequestGet(@RequestParam String url) {

        ResponseEntity<String> response = restClient.get(url, null, null, String.class);

        StringBuilder result = new StringBuilder();
        result.append("Status: ").append(response.getStatusCode()).append("</BR>");
        result.append("Headers: ").append(response.getHeaders()).append("</BR>");
        result.append("Body: ").append(response.getBody());
        return result.toString();
    }

    @PostMapping
    public String sendRequestPost(
            @RequestParam String url,
            @RequestBody(required = false) Request request) {

        ResponseEntity<String> response = restClient.post(url, request.getQueryParam(), request.getBody(), request.getContentType(), request.getHeader(), String.class);

        StringBuilder result = new StringBuilder();
        result.append("Status: ").append(response.getStatusCode()).append("\n");
        result.append("Headers: ").append(response.getHeaders()).append("\n");
        result.append("Body: ").append(response.getBody());
        return result.toString();
    }
}
