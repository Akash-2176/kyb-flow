package dev.akashmg.kybflow.ai;

import java.util.List;

/** Everything the summariser may see about a case: the inputs, check findings and the score. */
public record CaseFacts(String legalName, String gstin, String cin, List<String> directors,
                        int riskScore, String riskLevel, List<String> riskReasons, List<String> checkLines) {}
