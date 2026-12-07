package com.auth.backend.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public class ChatRequestDTO {

    @NotBlank(message = "Message cannot be empty")
    private String message;

    private List<ChatTurn> history;

    private List<Long> lastShownToyIds;

    private String customSpaceUrl;

    public static class ChatTurn {
        private String role;
        private String content;

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public List<ChatTurn> getHistory() { return history; }
    public void setHistory(List<ChatTurn> history) { this.history = history; }

    public List<Long> getLastShownToyIds() { return lastShownToyIds; }
    public void setLastShownToyIds(List<Long> lastShownToyIds) { this.lastShownToyIds = lastShownToyIds; }

    public String getCustomSpaceUrl() { return customSpaceUrl; }
    public void setCustomSpaceUrl(String customSpaceUrl) { this.customSpaceUrl = customSpaceUrl; }
}
