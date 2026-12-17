package es.deusto.sd.ecoembes.client.proxies;

import java.util.List;
import es.deusto.sd.ecoembes.client.data.*;

public interface IEcoembesServiceProxy {
    String login(String email, String password);
    void logout(String token);
    List<DumpsterDTO> getAllDumpsters(String token);
    DumpsterDTO createDumpster(int dumpID, String location, int capacity, String token);
    List<DumpsterDTO> getDumpsterStatus(String postCode, String date, String token);
    List<DumpsterUsageDTO> getDumpsterUsage(int dumpID, String startDate, String endDate, String token);
    List<RecyclingPlantDTO> getRecyclingPlants(String token);
    float getRecyclingPlantCapacity(int plantId, String date, String token);
    void assignDumpstersToPlant(int plantId, List<DumpsterDTO> dumpsters, String token);
}