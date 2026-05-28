package com.aikgaps.aicgaps.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class ClassificationResult {
    @JsonProperty("isValid")
    private boolean isValid;
    private String rejectionReason;
    private List<ConceptItem> concepts;

    public ClassificationResult() {}

    @JsonProperty("isValid")
    public boolean isValid() { return isValid; }

    @JsonProperty("isValid")
    public void setValid(boolean valid) { isValid = valid; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public List<ConceptItem> getConcepts() { return concepts; }
    public void setConcepts(List<ConceptItem> concepts) { this.concepts = concepts; }

    public static class ConceptItem {
        private String topic;
        private String priority;
        private String contextNotes;

        public ConceptItem() {}

        public String getTopic() { return topic; }
        public void setTopic(String topic) { this.topic = topic; }

        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }

        public String getContextNotes() { return contextNotes; }
        public void setContextNotes(String contextNotes) { this.contextNotes = contextNotes; }
    }
}
