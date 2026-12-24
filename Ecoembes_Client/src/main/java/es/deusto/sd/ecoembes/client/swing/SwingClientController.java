package es.deusto.sd.ecoembes.client.swing;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Component;

import es.deusto.sd.ecoembes.client.data.DumpsterCreationDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterUsageDTO;
import es.deusto.sd.ecoembes.client.data.FillLevel;
import es.deusto.sd.ecoembes.client.data.RecyclingPlantDTO;
import es.deusto.sd.ecoembes.client.proxies.IEcoembesServiceProxy;

/**
 * Client controller: keeps the session (token) of the employee and calls the server through the service proxy.
 * The GUI only talks to this class.
 */
@Component
public class SwingClientController {

    private final IEcoembesServiceProxy proxy;
    private String token;
    private String email;

    public SwingClientController(IEcoembesServiceProxy proxy) {
        this.proxy = proxy;
    }

    public boolean login(String email, String password) {
        String received = proxy.login(email, password);
        if (received != null && !received.isBlank()) {
            token = received.trim();
            this.email = email;
            return true;
        }
        token = null;
        this.email = null;
        return false;
    }

    public void logout() {
        String current = token;
        token = null;
        email = null;
        if (current != null) {
            proxy.logout(current);
        }
    }

    public String getEmail() {
        return email;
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

    /** Capacity in tons, or null if the plant does not exist. */
    public Float getCapacity(long plantId, LocalDate date) {
        return proxy.getPlantCapacity(token, plantId, date);
    }

    public boolean assign(long plantId, List<Long> dumpsterIds) {
        return proxy.assignDumpsters(token, plantId, dumpsterIds);
    }
}
