package dev.akashmg.kybflow.vendors;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Stand-in for the GST and MCA registries. Loads made-up companies from JSON so the demo runs
 * offline. A real build would call GSTN and MCA21 through licensed data providers.
 */
@Component
public class MockRegistry {

    public record GstRecord(String legalName, String tradeName, String status, LocalDate registeredOn) {}

    public record McaRecord(String name, String status, LocalDate incorporatedOn, LocalDate lastAnnualFiling,
                            List<String> directors) {}

    private final Map<String, GstRecord> gst;
    private final Map<String, McaRecord> mca;

    public MockRegistry(ObjectMapper mapper) throws IOException {
        try (InputStream g = new ClassPathResource("mock/gst-registry.json").getInputStream();
             InputStream m = new ClassPathResource("mock/mca-registry.json").getInputStream()) {
            this.gst = mapper.readValue(g, new TypeReference<>() {});
            this.mca = mapper.readValue(m, new TypeReference<>() {});
        }
    }

    public GstRecord gst(String gstin) {
        return gst.get(gstin);
    }

    public McaRecord mca(String cin) {
        return mca.get(cin);
    }
}
