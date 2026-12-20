package example.worker;

import example.infrai.InfraiClient;
import java.io.IOException;

public final class QueueWorker {
    private final InfraiClient infrai;
    private final String queue;

    public QueueWorker(InfraiClient infrai, String queue) {
        this.infrai = infrai;
        this.queue = queue;
    }

    public String prepareQueues() throws IOException, InterruptedException {
        infrai.createQueue("nonprofit-jobs-dlq", "nonprofit-jobs-dlq", 0);
        return infrai.createQueue(queue, "nonprofit-jobs-dlq", 3);
    }

    public void enqueue(NonprofitJob job) throws IOException, InterruptedException {
        infrai.publish(queue, job.payload(), job.kind() + "-" + job.supporter() + "-" + job.campaign());
    }

    public String receiveBatch() throws IOException, InterruptedException {
        return infrai.consume(queue, 3, 30);
    }

    public String complete(String messageId) throws IOException, InterruptedException {
        return infrai.ack(queue, messageId);
    }

    public String retry(String messageId) throws IOException, InterruptedException {
        return infrai.nack(queue, messageId);
    }
}
