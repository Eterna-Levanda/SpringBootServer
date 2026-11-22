package and.learn.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.log4j.Log4j2;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Filtro che logga ogni request in ingresso (metodo, uri, header, parametri, body) PRIMA che arrivi al controller
 * e ogni response in uscita (status, header, body) DOPO che il controller ha risposto.
 * <p>
 * Request e response dello stesso scambio hanno lo stesso id tra parentesi quadre, cosi' si possono correlare.
 * <p>
 * Registrato con @WebFilter come FilterController (rilevato grazie a @ServletComponentScan). Il pattern /* lo applica
 * a tutte le request; l'ordine rispetto agli altri filtri non e' controllabile.
 * <p>
 * NOTA: si poteva fare anche in un altro modo, come bean Spring: al posto di @WebFilter bastano @Component e
 * @Order(Ordered.HIGHEST_PRECEDENCE + 10). In quel caso il filtro gira per primo (il CharacterEncodingFilter di
 * Spring Boot sta a HIGHEST_PRECEDENCE) e logga anche le request respinte da altri filtri; inoltre non serve
 * asyncSupported, che con @WebFilter va invece dichiarato (default false).
 * <p>
 * Limiti noti:
 * - Se il controller restituisce CompletableFuture / DeferredResult la risposta viene scritta in un secondo momento
 * (async dispatch) e questo filtro non la vede: nel log comparira' una response vuota.
 * - Gli header aggiunti dal container dopo il commit (Date, Connection, Content-Length calcolato dal wrapper) non
 * compaiono nella response loggata.
 */
@Log4j2
// asyncSupported = true: senza, le request a controller che restituiscono CompletableFuture/DeferredResult falliscono
@WebFilter(urlPatterns = "/*", filterName = "RequestResponseLoggingFilter", asyncSupported = true)
public class RequestResponseLoggingFilter extends OncePerRequestFilter {

    /* --- CONFIGURAZIONE (modifica questi valori) --- */

    // Oltre questa lunghezza il body viene troncato nel log (la request/response originale non viene toccata)
    private static final int MAX_BODY_LOG_CHARS = 10_000;

    // Header il cui valore viene mascherato nel log (nome in minuscolo). Svuota il Set per loggare tutto in chiaro.
    private static final Set<String> SENSITIVE_HEADERS = Set.of("authorization", "proxy-authorization", "cookie", "set-cookie");

    // Percorsi ignorati dal filtro (es. health check di Cloud Run). Svuota la lista per loggare proprio tutto.
    private static final List<String> EXCLUDED_PATH_PREFIXES = List.of("/actuator");

    /* ----------------------------------------------- */

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return EXCLUDED_PATH_PREFIXES.stream().anyMatch(uri::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String id = UUID.randomUUID().toString().substring(0, 8);
        long startNanos = System.nanoTime();

        // Il body di una request si puo' leggere una sola volta: se e' testuale lo leggo adesso, lo tengo in memoria
        // e lo rendo di nuovo disponibile al controller tramite il wrapper.
        HttpServletRequest requestToUse = isTextual(request.getContentType())
                ? new CachedBodyRequestWrapper(request)
                : request;

        logRequest(id, requestToUse);

        // Con SSE (text/event-stream) il wrapper della response bufferizzerebbe tutto fino alla fine e romperebbe lo streaming
        if (isStreaming(request)) {
            filterChain.doFilter(requestToUse, response);
            return;
        }

        // Il wrapper copia in memoria cio' che il controller scrive, cosi' dopo posso leggerlo e loggarlo
        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);
        try {
            filterChain.doFilter(requestToUse, responseWrapper);
        } finally {
            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
            logResponse(id, responseWrapper, elapsedMs);
            // Obbligatorio: senza questa chiamata il client riceve una response senza body
            responseWrapper.copyBodyToResponse();
        }
    }

    private void logRequest(String id, HttpServletRequest request) {
        try {
            String uri = request.getRequestURI() + (request.getQueryString() != null ? "?" + request.getQueryString() : "");
            log.info(">>> REQUEST  [{}] {} {} | remote={} | headers={} | params={} | body={}",
                    id, request.getMethod(), uri, request.getRemoteAddr(),
                    requestHeaders(request), requestParameters(request), requestBody(request));
        } catch (Exception e) {
            // Un problema nel logging non deve mai far fallire la request
            log.warn("Impossibile loggare la request [{}]", id, e);
        }
    }

    private void logResponse(String id, ContentCachingResponseWrapper response, long elapsedMs) {
        try {
            log.info("<<< RESPONSE [{}] status={} | time={}ms | headers={} | body={}",
                    id, response.getStatus(), elapsedMs, responseHeaders(response), responseBody(response));
        } catch (Exception e) {
            log.warn("Impossibile loggare la response [{}]", id, e);
        }
    }

    /* ---------- Formattazione ---------- */

    private static String requestHeaders(HttpServletRequest request) {
        Map<String, String> headers = new LinkedHashMap<>();
        Enumeration<String> names = request.getHeaderNames();
        while (names != null && names.hasMoreElements()) {
            String name = names.nextElement();
            headers.put(name, maskIfSensitive(name, String.join(", ", Collections.list(request.getHeaders(name)))));
        }
        return headers.toString();
    }

    private static String responseHeaders(ContentCachingResponseWrapper response) {
        Map<String, String> headers = new LinkedHashMap<>();
        for (String name : response.getHeaderNames()) {
            headers.put(name, maskIfSensitive(name, String.join(", ", response.getHeaders(name))));
        }
        return headers.toString();
    }

    private static String requestParameters(HttpServletRequest request) {
        String contentType = request.getContentType();
        // Con multipart lascio che sia Spring a leggere le parti, qui non le tocco
        if (contentType != null && contentType.toLowerCase(Locale.ROOT).startsWith("multipart/")) {
            return "[multipart: non letti]";
        }
        Map<String, String> params = new LinkedHashMap<>();
        request.getParameterMap().forEach((name, values) -> params.put(name, Arrays.toString(values)));
        return params.toString();
    }

    private static String requestBody(HttpServletRequest request) {
        if (request instanceof CachedBodyRequestWrapper wrapper) {
            byte[] body = wrapper.getBody();
            if (body.length == 0) {
                return "-";
            }
            return truncate(compact(new String(body, resolveCharset(request.getContentType(), request.getCharacterEncoding()))));
        }
        String contentType = request.getContentType();
        return contentType == null ? "-" : "[non loggato: " + contentType + "]";
    }

    private static String responseBody(ContentCachingResponseWrapper response) {
        byte[] body = response.getContentAsByteArray();
        if (body.length == 0) {
            return "-";
        }
        String contentType = response.getContentType();
        if (!isTextual(contentType)) {
            return "[non testuale: " + contentType + ", " + body.length + " bytes]";
        }
        return truncate(compact(new String(body, resolveCharset(contentType, response.getCharacterEncoding()))));
    }

    private static String maskIfSensitive(String headerName, String value) {
        return SENSITIVE_HEADERS.contains(headerName.toLowerCase(Locale.ROOT)) ? "***" : value;
    }

    // Il log resta su una sola riga: su Cloud Run ogni riga di stdout diventerebbe una voce di log separata
    private static String compact(String text) {
        return text.replaceAll("\\s*[\\r\\n]+\\s*", " ");
    }

    private static String truncate(String text) {
        if (text.length() <= MAX_BODY_LOG_CHARS) {
            return text;
        }
        return text.substring(0, MAX_BODY_LOG_CHARS) + "... [troncato, totale " + text.length() + " caratteri]";
    }

    /* ---------- Content type e charset ---------- */

    // True per text/*, json e xml (compresi application/problem+json ecc.). Esclusi form, multipart e binari.
    private static boolean isTextual(String contentType) {
        MediaType mediaType = parse(contentType);
        if (mediaType == null) {
            return false;
        }
        String subtype = mediaType.getSubtype();
        return "text".equals(mediaType.getType()) || isJson(mediaType)
                || "xml".equals(subtype) || subtype.endsWith("+xml");
    }

    private static boolean isJson(MediaType mediaType) {
        return "json".equals(mediaType.getSubtype()) || mediaType.getSubtype().endsWith("+json");
    }

    private static boolean isStreaming(HttpServletRequest request) {
        String accept = request.getHeader("Accept");
        return accept != null && accept.contains(MediaType.TEXT_EVENT_STREAM_VALUE);
    }

    private static MediaType parse(String contentType) {
        if (contentType == null) {
            return null;
        }
        try {
            return MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            return null;
        }
    }

    /*
     * Ordine di scelta: charset dichiarato nel Content-Type, poi UTF-8 per il JSON, poi la codifica del servlet.
     * Il secondo passo serve perche' per una response JSON senza charset getCharacterEncoding() restituisce
     * ISO-8859-1 (default della specifica servlet) e gli accenti nel log verrebbero storpiati.
     */
    private static Charset resolveCharset(String contentType, String servletEncoding) {
        MediaType mediaType = parse(contentType);
        if (mediaType != null) {
            if (mediaType.getCharset() != null) {
                return mediaType.getCharset();
            }
            if (isJson(mediaType)) {
                return StandardCharsets.UTF_8;
            }
        }
        if (servletEncoding != null) {
            try {
                return Charset.forName(servletEncoding);
            } catch (IllegalArgumentException ignored) {
                // codifica sconosciuta: uso il default
            }
        }
        return StandardCharsets.UTF_8;
    }

    /**
     * Request che ha gia' letto il body in memoria e lo riespone a chi viene dopo (controller, message converter)
     * tramite getInputStream() e getReader(), come se non fosse mai stato letto.
     */
    private static class CachedBodyRequestWrapper extends HttpServletRequestWrapper {

        private final byte[] body;

        CachedBodyRequestWrapper(HttpServletRequest request) throws IOException {
            super(request);
            this.body = request.getInputStream().readAllBytes();
        }

        byte[] getBody() {
            return body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream source = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return source.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                    throw new UnsupportedOperationException("Lettura asincrona non supportata dal wrapper");
                }

                @Override
                public int read() {
                    return source.read();
                }

                @Override
                public int read(byte[] buffer, int offset, int length) {
                    return source.read(buffer, offset, length);
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(),
                    resolveCharset(getContentType(), getCharacterEncoding())));
        }
    }
}
