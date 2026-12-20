package example.worker;

public record NonprofitJob(String kind, String supporter, String campaign) {
    public String payload() {
        return "{\"kind\":\"" + kind + "\",\"supporter\":\"" + supporter
                + "\",\"campaign\":\"" + campaign + "\"}";
    }
}
