package dev.akashmg.kybflow.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Tries Claude when configured and falls back to the rules, so a case always gets a summary. */
public class SummaryService {

    private static final Logger log = LoggerFactory.getLogger(SummaryService.class);

    public record Result(ReviewSummary summary, String by) {}

    private final Summarizer primary;
    private final RuleSummarizer rules = new RuleSummarizer();

    public SummaryService(Summarizer primary) {
        this.primary = primary;
    }

    public Result summarize(CaseFacts facts) {
        if (primary != null) {
            try {
                return new Result(primary.summarize(facts), primary.name());
            } catch (Exception e) {
                log.warn("Summary by {} failed, using rules: {}", primary.name(), e.getMessage());
            }
        }
        return new Result(rules.summarize(facts), rules.name());
    }
}
