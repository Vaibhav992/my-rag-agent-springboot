package com.airesearch.listener;

import com.airesearch.dto.event.EventEnvelope;
import com.airesearch.dto.event.Events.AgentRunRequested;
import com.airesearch.dto.event.Topics;
import com.airesearch.service.AgentRunService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class AgentRunListener {

    private final AgentRunService agentRuns;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = Topics.AGENT_RUNS)
    void onRunRequested(String message) {
        EventEnvelope envelope = jsonMapper.readValue(message, EventEnvelope.class);
        AgentRunRequested request = jsonMapper.treeToValue(envelope.payload(), AgentRunRequested.class);

        agentRuns.execute(request.runId());
    }
}
