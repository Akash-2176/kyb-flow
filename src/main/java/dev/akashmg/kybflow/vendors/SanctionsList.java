package dev.akashmg.kybflow.vendors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Sanctions entries to screen against. Ships with a small sample list of made-up names. Point
 * kyb.sanctions.ofac-sdn-csv at a downloaded copy of OFAC's sdn.csv to screen against the real list.
 */
@Component
public class SanctionsList {

    private static final Logger log = LoggerFactory.getLogger(SanctionsList.class);

    public enum Kind { ENTITY, INDIVIDUAL, OTHER }

    public record Entry(String id, String name, Kind kind, String program, String source) {}

    private final List<Entry> entries = new ArrayList<>();

    public SanctionsList(@Value("${kyb.sanctions.ofac-sdn-csv:}") String ofacPath) throws IOException {
        try (Reader r = new InputStreamReader(new ClassPathResource("sanctions/sample-list.csv").getInputStream(),
                StandardCharsets.UTF_8)) {
            loadSample(r);
        }
        if (ofacPath != null && !ofacPath.isBlank()) {
            try (Reader r = Files.newBufferedReader(Path.of(ofacPath), StandardCharsets.UTF_8)) {
                int before = entries.size();
                loadOfacSdn(r);
                log.info("Loaded {} entries from OFAC SDN file {}", entries.size() - before, ofacPath);
            }
        }
    }

    public List<Entry> entries() {
        return entries;
    }

    private void loadSample(Reader reader) throws IOException {
        try (BufferedReader br = new BufferedReader(reader)) {
            String line = br.readLine(); // header
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                List<String> f = parseCsvLine(line);
                entries.add(new Entry(f.get(0), f.get(1), Kind.valueOf(f.get(2)), f.get(3), "sample list"));
            }
        }
    }

    /** OFAC sdn.csv columns: ent_num, SDN_Name, SDN_Type, Program, ... SDN_Type is "individual" or "-0-" for entities. */
    private void loadOfacSdn(Reader reader) throws IOException {
        try (BufferedReader br = new BufferedReader(reader)) {
            String line;
            while ((line = br.readLine()) != null) {
                List<String> f = parseCsvLine(line);
                if (f.size() < 4) continue;
                String type = f.get(2).trim().toLowerCase();
                Kind kind = type.equals("individual") ? Kind.INDIVIDUAL
                        : (type.equals("-0-") || type.isEmpty()) ? Kind.ENTITY : Kind.OTHER;
                if (kind == Kind.OTHER) continue; // vessels and aircraft
                entries.add(new Entry("OFAC-" + f.get(0).trim(), f.get(1).trim(), kind, f.get(3).trim(), "OFAC SDN"));
            }
        }
    }

    static List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                else if (c == '"') quoted = false;
                else cur.append(c);
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString());
        return out;
    }
}
