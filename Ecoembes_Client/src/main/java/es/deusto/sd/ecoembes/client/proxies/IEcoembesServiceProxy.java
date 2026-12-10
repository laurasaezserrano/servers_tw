package es.deusto.sd.ecoembes.client.proxies;

import java.time.LocalDate;
import java.util.List;

import es.deusto.sd.ecoembes.client.data.DumpsterCreationDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterUsageDTO;
import es.deusto.sd.ecoembes.client.data.FillLevel;
import es.deusto.sd.ecoembes.client.data.PlantCapacityDTO;
import es.deusto.sd.ecoembes.client.data.RecyclingPlantDTO;

public interface IEcoembesServiceProxy {
    String login(String email, String password);
    boolean logout(String token);
    List<DumpsterDTO> getAllDumpsters(String token);
    DumpsterDTO createDumpster(String token, DumpsterCreationDTO dto);
    List<DumpsterUsageDTO> getDumpsterUsage(String token, long dumpsterId, LocalDate start, LocalDate end);
    FillLevel getDumpstersStatus(String token, String postalCode, LocalDate date);
    List<RecyclingPlantDTO> getRecyclingPlants(String token);
    PlantCapacityDTO getPlantCapacity(String token, long plantId, LocalDate date);
    boolean assignDumpsters(String token, long plantId, List<Long> dumpsterIds);
}