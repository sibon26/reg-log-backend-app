package com.auth.backend.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ChatResponseDTO {

    private String reply;
    private String mode; // HF_SPACE_RAG, HF_ROUTER_RAG, or LOCAL_MYSQL_RAG
    private int retrievedCount;
    private List<ToyDTO> suggestedToys = new ArrayList<>();
    private List<String> citations = new ArrayList<>();
    private List<ChatAction> actions = new ArrayList<>();

    public static class ChatAction {
        private String type;
        private String label;
        private boolean autoExecute = true;
        private Map<String, Object> payload;

        public ChatAction() {}

        public ChatAction(String type, String label, boolean autoExecute, Map<String, Object> payload) {
            this.type = type;
            this.label = label;
            this.autoExecute = autoExecute;
            this.payload = payload;
        }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }

        public boolean isAutoExecute() { return autoExecute; }
        public void setAutoExecute(boolean autoExecute) { this.autoExecute = autoExecute; }

        public Map<String, Object> getPayload() { return payload; }
        public void setPayload(Map<String, Object> payload) { this.payload = payload; }
    }

    public ChatResponseDTO() {}

    public ChatResponseDTO(String reply, String mode, int retrievedCount,
                           List<ToyDTO> suggestedToys, List<String> citations,
                           List<ChatAction> actions) {
        this.reply = reply;
        this.mode = mode;
        this.retrievedCount = retrievedCount;
        this.suggestedToys = suggestedToys != null ? suggestedToys : new ArrayList<>();
        this.citations = citations != null ? citations : new ArrayList<>();
        this.actions = actions != null ? actions : new ArrayList<>();
    }

    public String getReply() { return reply; }
    public void setReply(String reply) { this.reply = reply; }

    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }

    public int getRetrievedCount() { return retrievedCount; }
    public void setRetrievedCount(int retrievedCount) { this.retrievedCount = retrievedCount; }

    public List<ToyDTO> getSuggestedToys() { return suggestedToys; }
    public void setSuggestedToys(List<ToyDTO> suggestedToys) { this.suggestedToys = suggestedToys; }

    public List<String> getCitations() { return citations; }
    public void setCitations(List<String> citations) { this.citations = citations; }

    public List<ChatAction> getActions() { return actions; }
    public void setActions(List<ChatAction> actions) { this.actions = actions; }
}
