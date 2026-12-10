package es.deusto.sd.ecoembes.client.swing;

@Component
public class SwingClientController {

    private final IEcoembesServiceProxy proxy;
    private String token;

    public SwingClientController(IEcoembesServiceProxy proxy) {
        this.proxy = proxy;
    }

    public boolean login(String email, String password) {
        token = proxy.login(email, password);
        return token != null;
    }

    public void logout() {
        if (token != null) {
            proxy.logout(token);
            token = null;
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