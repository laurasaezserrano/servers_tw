package es.deusto.sd.ecoembes.client.proxies;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import es.deusto.sd.ecoembes.client.data.*;

@Service
public class RestTemplateServiceProxy implements IEcoembesServiceProxy {

    private final RestTemplate restTemplate;
    private final String serverUrl;

    public RestTemplateServiceProxy(@Value("${ecoembes.server.url}") String serverUrl) {
        this.restTemplate = new RestTemplate();
        this.serverUrl = serverUrl;
    }

    @Override
    public String login(String email, String password) {
        String url = serverUrl + "/auth/login";
        Map<String, String> body = Map.of("email", email, "password", password);
        return restTemplate.postForObject(url, body, String.class);
    }

    @Override
    public void logout(String token) {
        String url = UriComponentsBuilder.fromHttpUrl(serverUrl + "/auth/logout")
                .queryParam("token", token).toUriString();
        restTemplate.postForObject(url, null, Void.class);
    }

    @Override
    public List<DumpsterDTO> getAllDumpsters(String token) {
        String url = UriComponentsBuilder.fromHttpUrl(serverUrl + "/dumpsters/")
                .queryParam("token", token).toUriString();
        ResponseEntity<DumpsterDTO[]> response = restTemplate.getForEntity(url, DumpsterDTO[].class);
        return response.getBody() != null ? Arrays.asList(response.getBody()) : List.of();
    }

    @Override
    public DumpsterDTO createDumpster(int dumpID, String location, int capacity, String token) {
        String url = UriComponentsBuilder.fromHttpUrl(serverUrl + "/dumpsters/dumpster")
                .queryParam("token", token).toUriString();
        DumpsterDTO dto = new DumpsterDTO(dumpID, location, capacity, 0, "GREEN");
        return restTemplate.postForObject(url, dto, DumpsterDTO.class);
    }

    @Override
    public List<DumpsterDTO> getDumpsterStatus(String postCode, String date, String token) {
        String url = UriComponentsBuilder.fromHttpUrl(serverUrl + "/dumpsters/status")
                .queryParam("postCode", postCode)
                .queryParam("date", date)
                .queryParam("token", token).toUriString();
        ResponseEntity<DumpsterDTO[]> response = restTemplate.getForEntity(url, DumpsterDTO[].class);
        return response.getBody() != null ? Arrays.asList(response.getBody()) : List.of();
    }

    @Override
    public List<DumpsterUsageDTO> getDumpsterUsage(int dumpID, String startDate, String endDate, String token) {
        String url = UriComponentsBuilder.fromHttpUrl(serverUrl + "/dumpsters/" + dumpID + "/usage")
                .queryParam("startDate", startDate)
                .queryParam("endDate", endDate)
                .queryParam("token", token).toUriString();
        ResponseEntity<DumpsterUsageDTO[]> response = restTemplate.getForEntity(url, DumpsterUsageDTO[].class);
        return response.getBody() != null ? Arrays.asList(response.getBody()) : List.of();
    }

    @Override
    public List<RecyclingPlantDTO> getRecyclingPlants(String token) {
        String url = UriComponentsBuilder.fromHttpUrl(serverUrl + "/recycling-plants")
                .queryParam("token", token).toUriString();
        ResponseEntity<RecyclingPlantDTO[]> response = restTemplate.getForEntity(url, RecyclingPlantDTO[].class);
        return response.getBody() != null ? Arrays.asList(response.getBody()) : List.of();
    }

    @Override
    public float getRecyclingPlantCapacity(int plantId, String date, String token) {
        String url = UriComponentsBuilder.fromHttpUrl(serverUrl + "/recycling-plants/" + plantId + "/capacity")
                .queryParam("date", date)
                .queryParam("token", token).toUriString();
        Float capacity = restTemplate.getForObject(url, Float.class);
        return capacity != null ? capacity : 0.0f;
    }

    @Override
    public void assignDumpstersToPlant(int plantId, List<DumpsterDTO> dumpsters, String token) {
        String url = UriComponentsBuilder.fromHttpUrl(serverUrl + "/dumpsters/recycling-plants/" + plantId + "/dumpsters")
                .queryParam("token", token).toUriString();
        restTemplate.postForObject(url, dumpsters, Void.class);
    }
}