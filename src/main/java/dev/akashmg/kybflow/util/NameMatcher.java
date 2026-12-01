package dev.akashmg.kybflow.util;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Fuzzy name matching for registry and sanctions checks. Names are normalised (case, accents,
 * punctuation, company suffixes), tokens are sorted so word order does not matter, then compared
 * with Jaro-Winkler.
 */
public final class NameMatcher {

    private static final Set<String> NOISE = Set.of(
            "PVT", "PRIVATE", "LTD", "LIMITED", "LLP", "INC", "CO", "COMPANY", "CORP", "CORPORATION",
            "THE", "AND", "M/S", "MS", "MR", "MRS", "DR", "FZE", "LLC", "GMBH");

    private NameMatcher() {}

    public static String normalize(String name) {
        if (name == null) return "";
        String ascii = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return Arrays.stream(ascii.toUpperCase().replace("&", " AND ").split("[^A-Z0-9]+"))
                .filter(t -> !t.isBlank() && !NOISE.contains(t))
                .sorted()
                .collect(Collectors.joining(" "));
    }

    /** Similarity from 0 to 1 after normalising both names. */
    public static double similarity(String a, String b) {
        String na = normalize(a), nb = normalize(b);
        if (na.isEmpty() || nb.isEmpty()) return 0;
        if (na.equals(nb)) return 1;
        return jaroWinkler(na, nb);
    }

    static double jaroWinkler(String s1, String s2) {
        int window = Math.max(0, Math.max(s1.length(), s2.length()) / 2 - 1);
        boolean[] m1 = new boolean[s1.length()], m2 = new boolean[s2.length()];
        int matches = 0;
        for (int i = 0; i < s1.length(); i++) {
            int from = Math.max(0, i - window), to = Math.min(s2.length() - 1, i + window);
            for (int j = from; j <= to; j++) {
                if (!m2[j] && s1.charAt(i) == s2.charAt(j)) {
                    m1[i] = m2[j] = true;
                    matches++;
                    break;
                }
            }
        }
        if (matches == 0) return 0;
        int transpositions = 0, k = 0;
        for (int i = 0; i < s1.length(); i++) {
            if (!m1[i]) continue;
            while (!m2[k]) k++;
            if (s1.charAt(i) != s2.charAt(k)) transpositions++;
            k++;
        }
        double m = matches;
        double jaro = (m / s1.length() + m / s2.length() + (m - transpositions / 2.0) / m) / 3.0;
        int prefix = 0;
        for (int i = 0; i < Math.min(4, Math.min(s1.length(), s2.length())); i++) {
            if (s1.charAt(i) == s2.charAt(i)) prefix++;
            else break;
        }
        return jaro + prefix * 0.1 * (1 - jaro);
    }
}
