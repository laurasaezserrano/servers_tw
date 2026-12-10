package es.deusto.sd.ecoembes.client.swing;

@Component
public class SwingClientController {
    private final IEcoembesServiceProxy proxy;
    private String token;

    public SwingClientController(IEcoembesServiceProxy proxy) { this.proxy = proxy; }

    public boolean login(String email, String pass) { token = proxy.login(email, pass); return token != null; }
    public void logout() { proxy.logout(token); token = null; }
    public List<DumpsterDTO> getDumpsters() { return proxy.getAllDumpsters(token); }
    public List<RecyclingPlantDTO> getPlants() { return proxy.getRecyclingPlants(token); }
    public PlantCapacityDTO getCapacity(long plantId, LocalDate d) { return proxy.getPlantCapacity(token, plantId, d); }
    public boolean assign(long plantId, List<Long> ids) { return proxy.assignDumpsters(token, plantId, ids); }
    public DumpsterDTO createDumpster(DumpsterCreationDTO dto) { return proxy.createDumpster(token, dto); }
    // usage + status the same way
}