package es.deusto.sd.ecoembes.client.data;

public class DumpsterUsageDTO {
    private String date; // Formato "YYYY-MM-DD"
    private int numContainers;
    private String fillLevel;

    public DumpsterUsageDTO() {}

    public DumpsterUsageDTO(String date, int numContainers, String fillLevel) {
        this.date = date;
        this.numContainers = numContainers;
        this.fillLevel = fillLevel;
    }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public int getNumContainers() { return numContainers; }
    public void setNumContainers(int numContainers) { this.numContainers = numContainers; }

    public String getFillLevel() { return fillLevel; }
    public void setFillLevel(String fillLevel) { this.fillLevel = fillLevel; }
}