package es.deusto.sd.ecoembes.client.swing;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Component;

import es.deusto.sd.ecoembes.client.data.DumpsterCreationDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterUsageDTO;
import es.deusto.sd.ecoembes.client.data.FillLevel;
import es.deusto.sd.ecoembes.client.data.PlantCapacityDTO;
import es.deusto.sd.ecoembes.client.data.RecyclingPlantDTO;
import es.deusto.sd.ecoembes.client.proxies.IEcoembesServiceProxy;

@Component
public class SwingClientController {

    private final IEcoembesServiceProxy proxy;
    private String token;

    public SwingClientController(IEcoembesServiceProxy proxy) {
        this.proxy = proxy;
    }

    public boolean login(String email, String password) {
        token = proxy.login(email, password);
        if (token != null && !token.isBlank()) {
            token = token.trim();
            return true;
        }
        token = null;
        return false;
    }

    public void logout() {
    	String current = token;
        token = null;
        if (current != null) {
            proxy.logout(current);
        }
    }

    public List<DumpsterDTO> getDumpsters() {
        return proxy.getAllDumpsters(token);
    }

    public DumpsterDTO createDumpster(DumpsterCreationDTO dto) {
        return proxy.createDumpster(token, dto);
    }

    public List<DumpsterUsageDTO> getUsage(long dumpsterId, LocalDate start, LocalDate end) {
        return proxy.getDumpsterUsage(token, dumpsterId, start, end);
    }

    public FillLevel getStatus(String postalCode, LocalDate date) {
        return proxy.getDumpstersStatus(token, postalCode, date);
    }

    public List<RecyclingPlantDTO> getPlants() {
        return proxy.getRecyclingPlants(token);
    }

    public PlantCapacityDTO getCapacity(long plantId, LocalDate date) {
        return proxy.getPlantCapacity(token, plantId, date);
    }

    public boolean assign(long plantId, List<Long> dumpsterIds) {
        return proxy.assignDumpsters(token, plantId, dumpsterIds);
    }
}