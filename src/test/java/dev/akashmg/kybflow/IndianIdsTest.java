package dev.akashmg.kybflow;

import dev.akashmg.kybflow.util.IndianIds;
import dev.akashmg.kybflow.util.NameMatcher;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IndianIdsTest {

    @Test
    void gstinChecksum() {
        assertThat(IndianIds.isValidGstin("27AAPFU0939F1ZV")).isTrue();   // widely published sample GSTIN
        assertThat(IndianIds.isValidGstin("27AAPFU0939F1ZA")).isFalse();  // wrong check character
        assertThat(IndianIds.isValidGstin("27AAPFU0939F1Z")).isFalse();   // too short
        assertThat(IndianIds.isValidGstin(null)).isFalse();
        assertThat(IndianIds.panFromGstin("27AAPFU0939F1ZV")).isEqualTo("AAPFU0939F");
    }

    @Test
    void cinFormat() {
        assertThat(IndianIds.isValidCin("U17110TN2015PTC101234")).isTrue();
        assertThat(IndianIds.cinState("U17110TN2015PTC101234")).isEqualTo("TN");
        assertThat(IndianIds.isValidCin("X17110TN2015PTC101234")).isFalse();
    }

    @Test
    void nameMatching() {
        assertThat(NameMatcher.similarity("Thiran Textiles Pvt Ltd", "Thiran Textiles Private Limited")).isEqualTo(1.0);
        assertThat(NameMatcher.similarity("Dremov Viktor", "Viktor Dremov")).isEqualTo(1.0);
        assertThat(NameMatcher.similarity("José Ramírez", "Jose Ramirez")).isEqualTo(1.0);
        assertThat(NameMatcher.similarity("Viktor Dremow", "Viktor Dremov")).isGreaterThan(0.93);
        assertThat(NameMatcher.similarity("Meena Raghavan", "Viktor Dremov")).isLessThan(0.7);
    }
}
