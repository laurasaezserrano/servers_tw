package es.deusto.sd.ecoembes.client.data;

public class DumpsterDTO {
    private int dumpID;
    private String location;
    private String postCode;
    private int capacity;
    private int numContainers;
    private String fillLevel; // "GREEN", "ORANGE", "RED"

    public DumpsterDTO() {}

    public DumpsterDTO(int dumpID, String location, String postCode, int capacity, int numContainers, String fillLevel) {
        this.dumpID = dumpID;
        this.location = location;
        this.postCode = postCode;
        this.capacity = capacity;
        this.numContainers = numContainers;
        this.fillLevel = fillLevel;
    }

    public int getDumpID() { return dumpID; }
    public void setDumpID(int dumpID) { this.dumpID = dumpID; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getPostCode() { return postCode; }
    public void setPostCode(String postCode) { this.postCode = postCode; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    public int getNumContainers() { return numContainers; }
    public void setNumContainers(int numContainers) { this.numContainers = numContainers; }

    public String getFillLevel() { return fillLevel; }
    public void setFillLevel(String fillLevel) { this.fillLevel = fillLevel; }
}