package dev.akashmg.kybflow.vendors;

import dev.akashmg.kybflow.checks.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.time.Clock;

@Configuration
public class McaVendors {

    @Bean
    KybVendor mcaDirect(MockRegistry registry, Clock clock, Environment env) {
        return vendor("mca21-direct", registry, clock, env);
    }

    @Bean
    KybVendor corpDataApi(MockRegistry registry, Clock clock, Environment env) {
        return vendor("corp-data-api", registry, clock, env);
    }

    private static KybVendor vendor(String name, MockRegistry registry, Clock clock, Environment env) {
        SimulatedNetwork network = new SimulatedNetwork(name, env);
        return new KybVendor() {
            public String name() { return name; }
            public CheckType type() { return CheckType.MCA; }
            public VendorResult check(CheckRequest request) throws Exception {
                network.call();
                return McaCheck.run(request, registry, clock);
            }
        };
    }
}
