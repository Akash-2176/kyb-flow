package dev.akashmg.kybflow.web;

import dev.akashmg.kybflow.service.CaseService;
import dev.akashmg.kybflow.service.Views.OpenCaseRequest;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;

/** Opens five sample cases at startup. Every company, person and ID here is made up. */
@Configuration
@Profile("!test")
public class SeedData {

    static final List<OpenCaseRequest> SAMPLES = List.of(
            new OpenCaseRequest("Thiran Textiles Pvt Ltd", "33AABCT4821K1ZF", "U17110TN2015PTC101234",
                    List.of("Meena Raghavan", "Arul Selvam")),
            new OpenCaseRequest("Kovai Precision Tools Private Limited", "33AAGCK7314M1ZD", "U29220TN2019PTC128877",
                    List.of("Karthik Subramanian", "Ravi Shankar")),
            new OpenCaseRequest("Bluefin Exim Private Limited", "29AADCB5590Q1ZW", "U51909KA2017PTC104455",
                    List.of("Rohan Desai")),
            new OpenCaseRequest("Nilgiri Agro Foods Private Limited", "33AAHCN2087R1ZV", "U01400TN2020PTC135012",
                    List.of("Suresh Nair", "Viktor Dremov")),
            new OpenCaseRequest("Saffron Fintech Private Limited", "29AAJCS6612P1ZM", "U66190KA2026PTC190321",
                    List.of("Neha Kulkarni")));

    @Bean
    ApplicationRunner seedCases(CaseService service) {
        return args -> SAMPLES.forEach(s -> service.open(s, "seed"));
    }
}
