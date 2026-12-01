package dev.akashmg.kybflow.ai;

public interface Summarizer {
    String name();
    ReviewSummary summarize(CaseFacts facts) throws Exception;
}
