package dev.akashmg.kybflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CaseApiTest {

    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-12-01T06:30:00Z"), ZoneId.of("Asia/Kolkata"));
        }
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private JsonNode open(String name, String gstin, String cin, String... directors) throws Exception {
        String body = mapper.writeValueAsString(new java.util.LinkedHashMap<String, Object>() {{
            put("legalName", name); put("gstin", gstin); put("cin", cin); put("directors", directors);
        }});
        String json = mvc.perform(post("/api/cases").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(json);
    }

    private static String findings(JsonNode detail) {
        return detail.get("riskReasons").toString();
    }

    @Test
    void cleanCompanyIsAutoApproved() throws Exception {
        JsonNode d = open("Thiran Textiles Pvt Ltd", "33AABCT4821K1ZF", "U17110TN2015PTC101234", "Meena Raghavan", "Arul Selvam");
        assertThat(d.at("/kybCase/status").asText()).isEqualTo("AUTO_APPROVED");
        assertThat(d.at("/kybCase/riskScore").asInt()).isZero();
        assertThat(d.get("checks")).hasSize(3);
        assertThat(d.at("/summary/suggestion").asText()).isEqualTo("APPROVE");
    }

    @Test
    void nameAndDirectorMismatchGoesToReview() throws Exception {
        JsonNode d = open("Kovai Precision Tools Private Limited", "33AAGCK7314M1ZD", "U29220TN2019PTC128877",
                "Karthik Subramanian", "Ravi Shankar");
        assertThat(d.at("/kybCase/status").asText()).isEqualTo("IN_REVIEW");
        assertThat(d.at("/kybCase/riskLevel").asText()).isEqualTo("MEDIUM");
        assertThat(findings(d)).contains("GSTIN_NAME_MISMATCH").contains("MCA_DIRECTOR_NOT_LISTED");
    }

    @Test
    void sanctionedDirectorNeedsAReasonToApprove() throws Exception {
        JsonNode d = open("Nilgiri Agro Foods Private Limited", "33AAHCN2087R1ZV", "U01400TN2020PTC135012",
                "Suresh Nair", "Viktor Dremov");
        long id = d.at("/kybCase/id").asLong();
        assertThat(d.at("/kybCase/riskLevel").asText()).isEqualTo("HIGH");
        assertThat(findings(d)).contains("SANCTIONS_PERSON_MATCH");
        assertThat(d.at("/summary/suggestion").asText()).isEqualTo("REJECT");

        mvc.perform(post("/api/cases/" + id + "/decision").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\",\"reviewer\":\"priya\",\"note\":\"looks fine\"}"))
                .andExpect(status().isBadRequest());

        String json = mvc.perform(post("/api/cases/" + id + "/decision").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECT\",\"reviewer\":\"priya\",\"note\":\"Director is a confirmed sanctions match.\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode decided = mapper.readTree(json);
        assertThat(decided.at("/kybCase/status").asText()).isEqualTo("REJECTED");
        assertThat(decided.get("events").toString()).contains("REJECTED").contains("priya");

        // A decided case cannot be decided again.
        mvc.perform(post("/api/cases/" + id + "/decision").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\",\"reviewer\":\"priya\",\"note\":\"changed my mind about this one entirely\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void struckOffCompanyWithCancelledGstIsHighRisk() throws Exception {
        JsonNode d = open("Bluefin Exim Private Limited", "29AADCB5590Q1ZW", "U51909KA2017PTC104455", "Rohan Desai");
        assertThat(d.at("/kybCase/riskLevel").asText()).isEqualTo("HIGH");
        assertThat(findings(d)).contains("GSTIN_CANCELLED").contains("MCA_STRUCK_OFF").contains("MCA_FILINGS_OVERDUE");
    }

    @Test
    void newCompanyWithPossibleSanctionsMatchGoesToReview() throws Exception {
        JsonNode d = open("Saffron Fintech Private Limited", "29AAJCS6612P1ZM", "U66190KA2026PTC190321", "Neha Kulkarni");
        assertThat(d.at("/kybCase/status").asText()).isEqualTo("IN_REVIEW");
        assertThat(findings(d)).contains("MCA_RECENTLY_INCORPORATED").contains("SANCTIONS_POSSIBLE_MATCH");
    }

    @Test
    void badGstinIsCaughtBeforeAnyLookup() throws Exception {
        JsonNode d = open("Thiran Textiles Pvt Ltd", "33AABCT4821K1ZA", "U17110TN2015PTC101234", "Meena Raghavan");
        assertThat(findings(d)).contains("GSTIN_INVALID");
    }

    @Test
    void validationAndNotFound() throws Exception {
        mvc.perform(post("/api/cases").contentType(MediaType.APPLICATION_JSON).content("{\"legalName\":\"\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/cases/99999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/vendors")).andExpect(status().isOk());
    }
}
