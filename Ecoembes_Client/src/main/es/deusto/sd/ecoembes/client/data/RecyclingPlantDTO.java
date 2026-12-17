package es.deusto.sd.ecoembes.client.data;

public class RecyclingPlantDTO {
    private int plantID;
    private String name;
    private float capacity;

    public RecyclingPlantDTO() {}

    public RecyclingPlantDTO(int plantID, String name, float capacity) {
        this.plantID = plantID;
        this.name = name;
        this.capacity = capacity;
    }

    public int getPlantID() { return plantID; }
    public void setPlantID(int plantID) { this.plantID = plantID; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public float getCapacity() { return capacity; }
    public void setCapacity(float capacity) { this.capacity = capacity; }
}