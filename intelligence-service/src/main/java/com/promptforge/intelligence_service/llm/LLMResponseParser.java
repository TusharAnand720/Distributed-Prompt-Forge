package com.promptforge.intelligence_service.llm;

import com.promptforge.common_lib.enums.ChatEventStatus;
import com.promptforge.common_lib.enums.ChatEventType;
import com.promptforge.intelligence_service.entity.ChatEvent;
import com.promptforge.intelligence_service.entity.ChatMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@Slf4j
public class LLMResponseParser {

    private static final Pattern GENERATE_TAG_PATTERN = Pattern.compile(
            "(<(message|file|tool)([^>]*)>)([\\s\\S]*?)(</\\2>)",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern ATTRIBUTE_PATTERN = Pattern.compile(
            "(path|args)=\"([^\"]+)\""
    );

    public List<ChatEvent> parseChatEvents(String fullResponse, ChatMessage parentChatMessage) {

        List<ChatEvent> chatEvents = new ArrayList<>();
        int orderCount = 1;
        Matcher matcher = GENERATE_TAG_PATTERN.matcher(fullResponse);

        while (matcher.find()) {
            String tagName = matcher.group(2).toLowerCase();
            String attributes = matcher.group(3);
            String content = matcher.group(4).trim();

            Map<String, String> attrMap = extractAttributes(attributes);

            ChatEvent.ChatEventBuilder builder = ChatEvent.builder()
                    .chatMessage(parentChatMessage)
                    .content(content)
                    .sequenceOrder(orderCount++)
                    .status(ChatEventStatus.CONFIRMED);

            switch (tagName) {
                case "message" -> {
                    builder.type(ChatEventType.MESSAGE);
                }
                case "file" -> {
                    builder.type(ChatEventType.FILE_EDIT);
                    builder.status(ChatEventStatus.PENDING);
                    builder.filePath(attrMap.get("path"));
                }
                case "tool" -> {
                    builder.type(ChatEventType.TOOL_LOG);
                    builder.metadata(attrMap.get("args"));
                }
                default -> {
                    log.warn("Unknown tag: {}", tagName);
                    continue;
                }
            }
            chatEvents.add(builder.build());
        }
        return chatEvents;
    }

    private Map<String, String> extractAttributes(String attributes) {
        Map<String, String> attributesMap = new HashMap<>();
        if (attributes == null) {
            return attributesMap;
        }
        Matcher matcher = ATTRIBUTE_PATTERN.matcher(attributes);
        while (matcher.find()) {
            attributesMap.put(matcher.group(1).toLowerCase(), matcher.group(2));
        }

        return attributesMap;
    }
}
