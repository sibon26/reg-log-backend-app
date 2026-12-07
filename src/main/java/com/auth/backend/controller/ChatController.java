package com.auth.backend.controller;

import com.auth.backend.dto.ApiResponse;
import com.auth.backend.dto.ChatRequestDTO;
import com.auth.backend.dto.ChatResponseDTO;
import com.auth.backend.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse> getStatus() {
        return ResponseEntity.ok(ApiResponse.success("RAG assistant status retrieved", chatService.getChatStatus()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse> askAssistant(
            @Valid @RequestBody ChatRequestDTO request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String email = userDetails != null ? userDetails.getUsername() : null;
        ChatResponseDTO response = chatService.askAssistant(request, email);
        return ResponseEntity.ok(ApiResponse.success("Assistant reply generated", response));
    }
}
