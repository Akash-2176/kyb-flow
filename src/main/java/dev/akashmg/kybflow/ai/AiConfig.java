package dev.akashmg.kybflow.ai;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    SummaryService summaryService(@Value("${kyb.ai.enabled:true}") boolean enabled,
                                  @Value("${kyb.ai.model:claude-opus-5-5}") String model) {
        String key = System.getenv("ANTHROPIC_API_KEY");
        if (enabled && key != null && !key.isBlank()) {
            log.info("KYB Flow: Claude ({}) writes reviewer summaries, rules as fallback", model);
            return new SummaryService(new ClaudeSummarizer(AnthropicOkHttpClient.fromEnv(), model));
        }
        log.info("KYB Flow: no ANTHROPIC_API_KEY set, using rule-based summaries");
        return new SummaryService(null);
    }
}
