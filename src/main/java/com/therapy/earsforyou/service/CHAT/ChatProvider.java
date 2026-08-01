package com.therapy.earsforyou.service.CHAT;

import java.util.List;
import java.util.Map;

public interface ChatProvider {
    String generateTherapyResponse(String userMessage, List<Map<String, String>> conversationHistory, String userContext);
}
