package dev.akashmg.kybflow.checks;

import java.util.List;

public record CheckRequest(String legalName, String gstin, String cin, List<String> directors) {}
