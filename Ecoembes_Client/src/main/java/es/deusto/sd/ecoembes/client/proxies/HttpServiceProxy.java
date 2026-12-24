package es.deusto.sd.ecoembes.client.proxies;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import es.deusto.sd.ecoembes.client.data.DumpsterCreationDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterUsageDTO;
import es.deusto.sd.ecoembes.client.data.FillLevel;
import es.deusto.sd.ecoembes.client.data.LoginRequestDTO;
import es.deusto.sd.ecoembes.client.data.RecyclingPlantDTO;

/**
 * Service Proxy: the only class of the client that knows how to talk to the Ecoembes server (HTTP/REST).
 * The server address comes from application.properties.
 */
@Component
public class HttpServiceProxy implements IEcoembesServiceProxy {

    // The error body of the server is JSON: {"status":409, "error":"Conflict", "message":"reason", ...}
    private static final Pattern MESSAGE = Pattern.compile("\"message\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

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
            return null; // wrong e-mail or password
        } catch (RestClientException e) {
            throw toClientException(e);
        }
    }

    @Override
    public boolean logout(String token) {
        try {
            restClient.post().uri(baseUrl + "/auth/logout?token={t}", token)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.Unauthorized e) {
            return false;
        } catch (RestClientException e) {
            throw toClientException(e);
        }
    }

    @Override
    public List<DumpsterDTO> getAllDumpsters(String token) {
        try {
            return restClient.get()
                    .uri(baseUrl + "/dumpsters/all-dumpsters?token={t}", token)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<DumpsterDTO>>() { });
        } catch (RestClientException e) {
            throw toClientException(e);
        }
    }

    @Override
    public DumpsterDTO createDumpster(String token, DumpsterCreationDTO dto) {
        try {
            return restClient.post()
                    .uri(baseUrl + "/dumpsters/new-dumpster?token={t}", token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(dto)
                    .retrieve()
                    .body(DumpsterDTO.class);
        } catch (RestClientException e) {
            throw toClientException(e);
        }
    }

    @Override
    public List<DumpsterUsageDTO> getDumpsterUsage(String token, long dumpsterId, LocalDate start, LocalDate end) {
        try {
            return restClient.get()
                    .uri(baseUrl + "/dumpsters/{id}/usage?token={t}&startDate={s}&endDate={e}",
                            dumpsterId, token, start.toString(), end.toString())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<DumpsterUsageDTO>>() { });
        } catch (HttpClientErrorException.NotFound e) {
            return null; // the dumpster does not exist
        } catch (RestClientException e) {
            throw toClientException(e);
        }
    }

    @Override
    public FillLevel getDumpstersStatus(String token, String postalCode, LocalDate date) {
        try {
            return restClient.get()
                    .uri(baseUrl + "/dumpsters/status?token={t}&postalCode={pc}&date={d}",
                            token, postalCode, date.toString())
                    .retrieve()
                    .body(FillLevel.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null; // no data for that area and day
        } catch (RestClientException e) {
            throw toClientException(e);
        }
    }

    @Override
    public List<RecyclingPlantDTO> getRecyclingPlants(String token) {
        try {
            return restClient.get()
                    .uri(baseUrl + "/dumpsters/recycling-plants?token={t}", token)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<RecyclingPlantDTO>>() { });
        } catch (RestClientException e) {
            throw toClientException(e);
        }
    }

    @Override
    public Float getPlantCapacity(String token, long plantId, LocalDate date) {
        try {
            return restClient.get()
                    .uri(baseUrl + "/dumpsters/recycling-plants/{p}/capacity?token={t}&date={d}",
                            plantId, token, date.toString())
                    .retrieve()
                    .body(Float.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null; // the plant does not exist
        } catch (RestClientException e) {
            throw toClientException(e);
        }
    }

    /**
     * Assigns the dumpsters to the plant. It returns true when the server accepted the assignment;
     * otherwise an EcoembesClientException explains why (not enough capacity, unknown dumpster...).
     */
    @Override
    public boolean assignDumpsters(String token, long plantId, List<Long> dumpsterIds) {
        try {
            restClient.post()
                    .uri(baseUrl + "/dumpsters/recycling-plants/{p}/dumpsters?token={t}", plantId, token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(dumpsterIds)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (RestClientException e) {
            throw toClientException(e);
        }
    }

    // Converts the errors of RestClient into a message that can be shown to the user
    private EcoembesClientException toClientException(RestClientException e) {
        if (e instanceof RestClientResponseException response) {
            int status = response.getStatusCode().value();
            if (status == 401) {
                return new EcoembesClientException("Your session is not valid. Please log in again.", e);
            }
            String reason = extractReason(response.getResponseBodyAsString());
            if (reason != null) {
                return new EcoembesClientException(reason, e);
            }
            return new EcoembesClientException("The server rejected the request (status " + status + ").", e);
        }
        if (e instanceof ResourceAccessException) {
            return new EcoembesClientException("Cannot connect to the Ecoembes server at " + baseUrl
                    + ". Check that it is running.", e);
        }
        return new EcoembesClientException("The request failed: " + e.getMessage(), e);
    }

    private String extractReason(String body) {
        if (body == null) {
            return null;
        }
        Matcher matcher = MESSAGE.matcher(body);
        if (matcher.find() && !matcher.group(1).isBlank()) {
            return matcher.group(1).replace("\\\"", "\"").replace("\\\\", "\\");
        }
        return null;
    }
}
