package dev.akashmg.kybflow.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

public record ReviewSummary(
        @JsonPropertyDescription("Two or three plain sentences a compliance reviewer reads first: what the business is and what stands out.")
        String summary,
        @JsonPropertyDescription("One of APPROVE, REJECT or REQUEST_INFO. A suggestion only; a human makes the decision.")
        String suggestion,
        @JsonPropertyDescription("Documents or answers to ask the business for, as short questions. Empty if nothing is needed.")
        List<String> askTheBusiness) {}
