package dev.akashmg.kybflow.vendors;

import org.springframework.core.env.Environment;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Adds latency and random failures to a mock vendor, so failover can be seen working.
 * Configured per vendor: kyb.vendors.NAME.failure-rate and kyb.vendors.NAME.latency-ms.
 */
public class SimulatedNetwork {

    private final String vendor;
    private final Environment env;

    public SimulatedNetwork(String vendor, Environment env) {
        this.vendor = vendor;
        this.env = env;
    }

    public void call() throws InterruptedException {
        double failureRate = env.getProperty("kyb.vendors." + vendor + ".failure-rate", Double.class, 0.0);
        long latency = env.getProperty("kyb.vendors." + vendor + ".latency-ms", Long.class, 0L);
        if (latency > 0) {
            Thread.sleep(latency / 2 + ThreadLocalRandom.current().nextLong(latency / 2 + 1));
        }
        if (failureRate > 0 && ThreadLocalRandom.current().nextDouble() < failureRate) {
            throw new IllegalStateException("HTTP 503 from upstream (simulated)");
        }
    }
}
