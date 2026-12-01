package dev.akashmg.kybflow.vendors;

import dev.akashmg.kybflow.checks.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/** Two GST providers over the same mock data, standing in for a direct source and an aggregator. */
@Configuration
public class GstVendors {

    @Bean
    KybVendor gstnDirect(MockRegistry registry, Environment env) {
        return vendor("gstn-direct", registry, env);
    }

    @Bean
    KybVendor gstAggregator(MockRegistry registry, Environment env) {
        return vendor("gst-aggregator", registry, env);
    }

    private static KybVendor vendor(String name, MockRegistry registry, Environment env) {
        SimulatedNetwork network = new SimulatedNetwork(name, env);
        return new KybVendor() {
            public String name() { return name; }
            public CheckType type() { return CheckType.GSTIN; }
            public VendorResult check(CheckRequest request) throws Exception {
                network.call();
                return GstinCheck.run(request, registry);
            }
        };
    }
}
