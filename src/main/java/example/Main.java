package example;

import example.infrai.InfraiClient;
import example.worker.NonprofitJob;
import example.worker.QueueWorker;

public final class Main {
    public static void main(String[] args) throws Exception {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("Set INFRAI_API_KEY first");
        QueueWorker worker = new QueueWorker(new InfraiClient(key), "nonprofit-jobs");
        worker.prepareQueues();
        worker.enqueue(new NonprofitJob("donor_receipt", "donor-17", "spring-reading"));
        worker.enqueue(new NonprofitJob("volunteer_reminder", "volunteer-8", "spring-reading"));
        worker.enqueue(new NonprofitJob("campaign_report", "board", "spring-reading"));
        System.out.println(worker.receiveBatch());
    }
}
