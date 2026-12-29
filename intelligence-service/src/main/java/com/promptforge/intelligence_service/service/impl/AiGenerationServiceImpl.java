package com.promptforge.intelligence_service.service.impl;

import com.promptforge.common_lib.enums.ChatEventStatus;
import com.promptforge.common_lib.enums.ChatEventType;
import com.promptforge.common_lib.enums.MessageRole;
import com.promptforge.common_lib.security.AuthUtil;
import com.promptforge.intelligence_service.client.WorkspaceClient;
import com.promptforge.intelligence_service.entity.ChatEvent;
import com.promptforge.intelligence_service.entity.ChatMessage;
import com.promptforge.intelligence_service.entity.ChatSession;
import com.promptforge.intelligence_service.entity.ChatSessionId;
import com.promptforge.intelligence_service.events.KafkaProducer;
import com.promptforge.intelligence_service.llm.LLMResponseParser;
import com.promptforge.intelligence_service.llm.PromptUtils;
import com.promptforge.intelligence_service.llm.advisors.FileTreeContextAdvisor;
import com.promptforge.intelligence_service.llm.tools.CodeGenerationTools;
import com.promptforge.intelligence_service.repository.ChatEventRepository;
import com.promptforge.intelligence_service.repository.ChatMessageRepository;
import com.promptforge.intelligence_service.repository.ChatSessionRepository;
import com.promptforge.intelligence_service.service.AiGenerationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.Generation;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiGenerationServiceImpl implements AiGenerationService {

    private final ChatClient chatClient;

    private final AuthUtil authUtil;

    private final WorkspaceClient workspaceClient;

    private final FileTreeContextAdvisor fileTreeContextAdvisor;

    private final LLMResponseParser llmResponseParser;

    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ChatEventRepository chatEventRepository;

    private final KafkaProducer kafkaProducer;

    @Override
    @PreAuthorize("@security.canEditProject(#projectId)")
    public Flux<String> streamResponse(String userMessage, Long projectId) {
        try {
            Long userId = authUtil.getCurrentUserId();

            ChatSession chatSession = createChatSessionIfNotExists(projectId, userId);

            Map<String, Object> advisorParams = Map.of(
                    "userId", userId,
                    "projectId", projectId
            );

            StringBuilder fullResponseBuffer = new StringBuilder();

            CodeGenerationTools codeGenerationTools = new CodeGenerationTools(projectId, userId, workspaceClient);

            AtomicReference<Long> startTime = new AtomicReference<>(System.currentTimeMillis());
            AtomicReference<Long> endTime = new AtomicReference<>(0L);
            AtomicReference<Usage> usageRef = new AtomicReference<>();

            return chatClient.prompt()
                    .system(PromptUtils.CODE_GENERATION_SYSTEM_PROMPT)
                    .user(userMessage)
                    .tools(codeGenerationTools)
                    .advisors(advisorSpec -> {
                        advisorSpec.params(advisorParams);
                        advisorSpec.advisors(fileTreeContextAdvisor);
                    })
                    .stream()
                    .chatResponse()
                    .doOnNext(response -> {
                        Generation g = response.getResult();
                        String content = g == null ? "" : Optional.ofNullable(g.getOutput().getText()).orElse("");
                        if (content != null && !content.isEmpty() && endTime.get() == 0L) {
                            endTime.set(System.currentTimeMillis());
                        }
                        if (response.getMetadata().getUsage() != null) {
                            usageRef.set(response.getMetadata().getUsage());
                        }
                        fullResponseBuffer.append(content);
                    })
                    .doOnComplete(() -> {
                        CompletableFuture.runAsync(() -> {
                            long duration = (endTime.get() - startTime.get()) / 1000;
                            finalizeChats(userMessage, chatSession, fullResponseBuffer.toString(), usageRef.get(), duration);
                        });
                    })
                    .doOnError(error -> log.error("Error during streaming for project : {} , error : {}", projectId, error.getMessage()))
                    .map(response -> {
                        Generation g = response.getResult();
                        return g == null ? "" : Optional.ofNullable(g.getOutput().getText()).orElse("");
                    });
        } catch (Exception e) {
            log.error(e.getMessage());
            return null;
        }
    }

    private ChatSession createChatSessionIfNotExists(Long projectId, Long userId) {
        ChatSessionId chatSessionId = new ChatSessionId(projectId, userId);
        ChatSession chatSession = chatSessionRepository.findById(chatSessionId).orElse(null);
        if (chatSession == null) {

            chatSession = ChatSession.builder()
                    .id(chatSessionId)
                    .build();

            chatSession = chatSessionRepository.save(chatSession);
        }
        return chatSession;
    }

    private void finalizeChats(String userPrompt, ChatSession chatSession, String fullText, Usage usage, long duration) {

        Long projectId = chatSession.getId().getProjectId();
        Long userId = chatSession.getId().getUserId();
//        if (usage != null) {
//            int totalToken = usage.getTotalTokens();
//            usageService.recordTokenUsage(chatSession.getId().getUserId(), totalToken);
//        }

        // saving user message
        ChatMessage userChatMessage = ChatMessage.builder()
                .chatSession(chatSession)
                .role(MessageRole.USER)
                .content(userPrompt)
                .build();
        chatMessageRepository.save(userChatMessage);

        // saving LLM message
        ChatMessage assistanceChatMessage = ChatMessage.builder()
                .chatSession(chatSession)
                .role(MessageRole.ASSISTANT)
                .content(fullText)
                .build();

        assistanceChatMessage = chatMessageRepository.save(assistanceChatMessage);

        List<ChatEvent> chatEventList = llmResponseParser.parseChatEvents(fullText, assistanceChatMessage);

        chatEventList.addFirst(ChatEvent.builder()
                .type(ChatEventType.THOUGHT)
                .chatMessage(assistanceChatMessage)
                .content("Thought for the response generated in " + duration + " seconds.")
                .sequenceOrder(0)
                .status(ChatEventStatus.CONFIRMED)
                .build());

        chatEventRepository.saveAll(chatEventList);

        chatEventList.stream()
                .filter(event -> event.getType() == ChatEventType.FILE_EDIT)
                .forEach(event -> {
                    String idempotencyKey = UUID.randomUUID().toString();
                    event.setIdempotencyKey(idempotencyKey);
                    kafkaProducer.produceFileStorageRequestEvent(projectId, userId, event);
                });

        chatEventRepository.saveAll(chatEventList);
    }
}
