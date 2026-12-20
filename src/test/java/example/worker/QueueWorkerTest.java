package example.worker;

public final class QueueWorkerTest {
    public static void main(String[] args) {
        NonprofitJob job = new NonprofitJob("donor_receipt", "donor-17", "spring-reading");
        String payload = job.payload();
        if (!payload.contains("\"kind\":\"donor_receipt\"")) throw new AssertionError(payload);
        if (!payload.contains("\"campaign\":\"spring-reading\"")) throw new AssertionError(payload);
        System.out.println("business decision passed: donor receipt keeps its campaign context");
    }
}
