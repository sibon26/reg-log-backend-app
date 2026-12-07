package com.auth.backend.service;

import com.auth.backend.dto.ChatRequestDTO;
import com.auth.backend.dto.ChatResponseDTO;

import java.util.Map;

public interface ChatService {
    ChatResponseDTO askAssistant(ChatRequestDTO request, String userEmail);
    Map<String, Object> getChatStatus();
}
