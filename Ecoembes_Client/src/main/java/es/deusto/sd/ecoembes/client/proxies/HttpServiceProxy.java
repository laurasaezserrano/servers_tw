package es.deusto.sd.ecoembes.client.proxies;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import es.deusto.sd.auctions.client.data.Article;
import es.deusto.sd.auctions.client.data.Category;
import es.deusto.sd.auctions.client.data.Credentials;
import es.deusto.sd.ecoembes.client.data.DumpsterDTO;
import es.deusto.sd.ecoembes.client.data.LoginRequestDTO;
import io.swagger.v3.oas.models.media.MediaType;

@Component
public class HttpServiceProxy implements IEcoembesServiceProxy {

    private final RestClient restClient;
    private final String baseUrl;

    public HttpServiceProxy(RestClient restClient,
            @Value("${ecoembes.server.url}") String url,
            @Value("${ecoembes.server.port}") int port) {
        this.restClient = restClient;
        this.baseUrl = url + ":" + port;
    }

    @Override
    public String login(String email, String password) {
        try {
            return restClient.post().uri(baseUrl + "/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new LoginRequestDTO(email, password))
                    .retrieve().body(String.class);
        } catch (HttpClientErrorException.Unauthorized e) {
            return null;
        }
    }

    @Override
    public List<DumpsterDTO> getAllDumpsters(String token) {
        return restClient.get().uri(baseUrl + "/dumpsters/all-dumpsters?token={t}", token)
                .retrieve().body(new ParameterizedTypeReference<List<DumpsterDTO>>() {});
    }

    @Override
    public boolean assignDumpsters(String token, long plantId, List<Long> ids) {
        try {
            restClient.post().uri(baseUrl + "/dumpsters/recycling-plants/{p}/dumpsters?token={t}", plantId, token)
                    .contentType(MediaType.APPLICATION_JSON).body(ids)
                    .retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.BadRequest e) {
            return false;
        }
    }
    // remaining methods follow the same pattern
}