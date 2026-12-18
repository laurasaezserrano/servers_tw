package es.deusto.sd.ecoembes.client.proxies;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import es.deusto.sd.ecoembes.client.data.DumpsterCreationDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterUsageDTO;
import es.deusto.sd.ecoembes.client.data.FillLevel;
import es.deusto.sd.ecoembes.client.data.LoginRequestDTO;
import es.deusto.sd.ecoembes.client.data.PlantCapacityDTO;
import es.deusto.sd.ecoembes.client.data.RecyclingPlantDTO;

import org.springframework.http.MediaType;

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
    public boolean logout(String token) {
		try {
			restClient.post().uri(baseUrl + "/auth/logout?token={t}", token)
					.retrieve()
					.toBodilessEntity();
			return true;
		} catch (HttpClientErrorException.Unauthorized e) {
			return false;
		}
	}

    @Override
    public List<DumpsterDTO> getAllDumpsters(String token) {
        return restClient.get()
                .uri(baseUrl + "/dumpsters/all-dumpsters?token={t}", token)
                .retrieve()
                .body(new ParameterizedTypeReference<List<DumpsterDTO>>() { });
    }

    @Override
    public DumpsterDTO createDumpster(String token, DumpsterCreationDTO dto) {
        return restClient.post()
                .uri(baseUrl + "/dumpsters/new-dumpster?token={t}", token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(dto)
                .retrieve()
                .body(DumpsterDTO.class);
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
            return null;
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
            return null;
        }
    }

    @Override
    public List<RecyclingPlantDTO> getRecyclingPlants(String token) {
        return restClient.get()
                .uri(baseUrl + "/dumpsters/recycling-plants?token={t}", token)
                .retrieve()
                .body(new ParameterizedTypeReference<List<RecyclingPlantDTO>>() { });
    }

    @Override
    public PlantCapacityDTO getPlantCapacity(String token, long plantId, LocalDate date) {
        try {
            return restClient.get()
                    .uri(baseUrl + "/dumpsters/recycling-plants/{p}/capacity?token={t}&date={d}",
                            plantId, token, date.toString())
                    .retrieve()
                    .body(PlantCapacityDTO.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        }
    }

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
        } catch (HttpClientErrorException.BadRequest e) {
            return false;
        }
    }
}