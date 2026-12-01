package dev.akashmg.kybflow.util;

import java.util.Map;
import java.util.regex.Pattern;

/** Format and checksum rules for Indian business identifiers. */
public final class IndianIds {

    private static final String BASE36 = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final Pattern GSTIN = Pattern.compile("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$");
    private static final Pattern CIN = Pattern.compile("^([LU])([0-9]{5})([A-Z]{2})([0-9]{4})([A-Z]{3})([0-9]{6})$");
    private static final Pattern PAN = Pattern.compile("^[A-Z]{5}[0-9]{4}[A-Z]$");

    private static final Map<String, String> GST_STATES = Map.ofEntries(
            Map.entry("07", "Delhi"), Map.entry("24", "Gujarat"), Map.entry("27", "Maharashtra"),
            Map.entry("29", "Karnataka"), Map.entry("32", "Kerala"), Map.entry("33", "Tamil Nadu"),
            Map.entry("36", "Telangana"), Map.entry("37", "Andhra Pradesh"));

    private IndianIds() {}

    /** True when the GSTIN has the right shape and its 15th character matches the mod-36 checksum. */
    public static boolean isValidGstin(String gstin) {
        if (gstin == null || !GSTIN.matcher(gstin).matches()) return false;
        return gstinCheckChar(gstin.substring(0, 14)) == gstin.charAt(14);
    }

    public static char gstinCheckChar(String first14) {
        int sum = 0;
        for (int i = 0; i < 14; i++) {
            int product = BASE36.indexOf(first14.charAt(i)) * (i % 2 == 0 ? 1 : 2);
            sum += product / 36 + product % 36;
        }
        return BASE36.charAt((36 - sum % 36) % 36);
    }

    /** The PAN embedded in characters 3 to 12 of a GSTIN. */
    public static String panFromGstin(String gstin) {
        return gstin.substring(2, 12);
    }

    public static String gstState(String gstin) {
        return GST_STATES.getOrDefault(gstin.substring(0, 2), "state code " + gstin.substring(0, 2));
    }

    public static boolean isValidPan(String pan) {
        return pan != null && PAN.matcher(pan).matches();
    }

    /** The 4th PAN character is the holder type. C is a company, F a firm or LLP, P a person. */
    public static char panHolderType(String pan) {
        return pan.charAt(3);
    }

    public static boolean isValidCin(String cin) {
        return cin != null && CIN.matcher(cin).matches();
    }

    /** The two-letter state code inside a CIN, such as TN or KA. */
    public static String cinState(String cin) {
        var m = CIN.matcher(cin);
        return m.matches() ? m.group(3) : null;
    }

    public static boolean cinIsListed(String cin) {
        return cin.charAt(0) == 'L';
    }

    /** Maps a GST state code to the two-letter code used in a CIN. */
    public static String gstStateToCinState(String gstin) {
        return switch (gstin.substring(0, 2)) {
            case "07" -> "DL";
            case "24" -> "GJ";
            case "27" -> "MH";
            case "29" -> "KA";
            case "32" -> "KL";
            case "33" -> "TN";
            case "36" -> "TG";
            case "37" -> "AP";
            default -> null;
        };
    }
}
