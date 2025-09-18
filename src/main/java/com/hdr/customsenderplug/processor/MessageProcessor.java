package com.hdr.customsenderplug.processor;

import com.hdr.customsenderplug.Config;
import com.hdr.customsenderplug.WebhookDto;
import lombok.extern.slf4j.Slf4j;

/**
 * 웹훅 메시지 가공 처리를 담당하는 통합 클래스
 * - 공통 가공 로직과 타입별 특화 로직을 분리하여 관리
 * - 가공 과정 히스토리 추적 기능 제공
 * - 디버그 모드 지원
 */
@Slf4j
public class MessageProcessor {
    
    private final Config config;
    private final MessageProcessingHistory history;
    private final boolean debugMode;
    
    public MessageProcessor() {
        this.config = Config.getConfig();
        this.history = new MessageProcessingHistory();
        this.debugMode = config.getString("webhook.debug.enabled", "false").equals("true");
    }
    
    /**
     * 메시지 가공 타입 열거형
     */
    public enum ProcessingType {
        INFRA("INFRA", "webhook.group.infra", "WHATAP_INFRA"),
        APM("APM", "webhook.group.apm", "WHATAP_APM"),
        APM_POD("APM_POD", "webhook.group.apmpod", "WHATAP_APM"),
        DB("DB", "webhook.group.db", "WHATAP_DB"),
        K8S("K8S", "webhook.group.k8s", "WHATAP_K8S");
        
        private final String typeName;
        private final String groupConfigKey;
        private final String defaultGroup;
        
        ProcessingType(String typeName, String groupConfigKey, String defaultGroup) {
            this.typeName = typeName;
            this.groupConfigKey = groupConfigKey;
            this.defaultGroup = defaultGroup;
        }
        
        public String getTypeName() { return typeName; }
        public String getGroupConfigKey() { return groupConfigKey; }
        public String getDefaultGroup() { return defaultGroup; }
    }
    
    /**
     * 타입별 메시지 가공 처리
     * 
     * @param dto 원본 WebhookDto
     * @param type 처리 타입
     * @return 가공된 WebhookDto
     */
    public WebhookDto processMessage(WebhookDto dto, ProcessingType type) {
        // 가공 히스토리 시작
        history.startProcessing(dto, type);
        
        if (debugMode) {
            log.debug("=== Message Processing Started ===");
            log.debug("Type: {}", type.getTypeName());
            log.debug("Original DTO: {}", dto);
        }
        
        // 1. 공통 전처리
        WebhookDto processedDto = performCommonPreProcessing(dto);
        history.addStep("Common Pre-Processing", processedDto);
        
        // 2. 타입별 특화 처리
        processedDto = performTypeSpecificProcessing(processedDto, type);
        history.addStep("Type-Specific Processing", processedDto);
        
        // 3. 공통 후처리
        processedDto = performCommonPostProcessing(processedDto, type);
        history.addStep("Common Post-Processing", processedDto);
        
        // 가공 히스토리 완료
        history.completeProcessing(processedDto);
        
        if (debugMode) {
            log.debug("Final DTO: {}", processedDto);
            log.debug("=== Message Processing Completed ===");
            history.logProcessingHistory();
        }
        
        // 가공 히스토리 로깅 (디버그 모드가 아니어도 간단한 로그는 남김)
        if (!debugMode && config.getString("webhook.logging.history", "true").equals("true")) {
            history.logSimpleHistory();
        }
        
        return processedDto;
    }
    
    /**
     * 공통 전처리: Null 체크, 빈 메시지 처리
     */
    private WebhookDto performCommonPreProcessing(WebhookDto dto) {
        String nullReplace = config.getString("webhook.message.nullreplace", "empty_value");
        
        // Null 체크
        if (dto.getLevel() == null) {
            dto.setLevel(nullReplace);
            if (debugMode) log.debug("Level null replaced with: {}", nullReplace);
        }
        if (dto.getOname() == null) {
            dto.setOname(nullReplace);
            if (debugMode) log.debug("Oname null replaced with: {}", nullReplace);
        }
        if (dto.getMessage() == null) {
            dto.setMessage(nullReplace);
            if (debugMode) log.debug("Message null replaced with: {}", nullReplace);
        }
        
        // 빈 메시지 처리
        if (dto.getMessage().equals("")) {
            String originalMessage = dto.getMessage();
            dto.setMessage(dto.getTitle());
            if (debugMode) log.debug("Empty message replaced with title: {} -> {}", originalMessage, dto.getMessage());
            
            if (dto.getTitle() != null && dto.getTitle().startsWith("LOG")) {
                String beforeReplace = dto.getMessage();
                dto.setMessage(dto.getMessage().replace("LOG", "LOG:"));
                if (debugMode) log.debug("LOG prefix processed: {} -> {}", beforeReplace, dto.getMessage());
            }
        }
        
        return dto;
    }
    
    /**
     * 타입별 특화 처리
     */
    private WebhookDto performTypeSpecificProcessing(WebhookDto dto, ProcessingType type) {
        String message = dto.getMessage();
        String separator = config.getString("webhook.message.seperator", "@");
        int idx = message.indexOf(separator);
        
        switch (type) {
            case INFRA:
            case APM:
            case DB:
                return processBasicSeparatorLogic(dto, idx, separator);
                
            case K8S:
            case APM_POD:
                return processAdvancedSeparatorLogic(dto, idx, separator, type);
                
            default:
                if (debugMode) log.debug("No specific processing for type: {}", type);
                return dto;
        }
    }
    
    /**
     * 기본 분리자 처리 로직 (INFRA, APM, DB)
     */
    private WebhookDto processBasicSeparatorLogic(WebhookDto dto, int idx, String separator) {
        if (idx > 0) {
            String message = dto.getMessage();
            String msgWithoutLabel = message.substring(0, idx);
            String label = message.substring(idx + 1);
            
            if (debugMode) {
                log.debug("Basic separator processing:");
                log.debug("  Original message: {}", message);
                log.debug("  Message without label: {}", msgWithoutLabel);
                log.debug("  Extracted label: {}", label);
            }
            
            dto.setOname(label);
            dto.setMessage(msgWithoutLabel);
        } else {
            if (debugMode) log.debug("No separator found, keeping original message");
        }
        
        return dto;
    }
    
    /**
     * 고급 분리자 처리 로직 (K8S, APM_POD) - 라벨 트리밍 포함
     */
    private WebhookDto processAdvancedSeparatorLogic(WebhookDto dto, int idx, String separator, ProcessingType type) {
        if (idx > 0) {
            String message = dto.getMessage();
            String msgWithoutLabel = message.substring(0, idx);
            String label = message.substring(idx + 1);
            String labelTrim = label.split("-")[0];
            
            if (debugMode) {
                log.debug("Advanced separator processing for {}:", type.getTypeName());
                log.debug("  Original message: {}", message);
                log.debug("  Message without label: {}", msgWithoutLabel);
                log.debug("  Extracted label: {}", label);
                log.debug("  Trimmed label: {}", labelTrim);
            }
            
            dto.setOname(labelTrim);
            dto.setMessage(msgWithoutLabel);
        } else {
            // K8S, APM_POD는 분리자가 없어도 oname 처리
            String originalOname = dto.getOname();
            if (originalOname != null) {
                String labelTrim = originalOname.split("-")[0];
                dto.setOname(labelTrim);
                
                if (debugMode) {
                    log.debug("No separator found, but processing oname for {}:", type.getTypeName());
                    log.debug("  Original oname: {}", originalOname);
                    log.debug("  Trimmed oname: {}", labelTrim);
                }
            }
        }
        
        return dto;
    }
    
    /**
     * 공통 후처리: Warning 레벨 변경, 메시지 그룹 설정
     */
    private WebhookDto performCommonPostProcessing(WebhookDto dto, ProcessingType type) {
        // Warning -> Major 변경
        if ("Warning".equals(dto.getLevel())) {
            String originalLevel = dto.getLevel();
            String newLevel = config.getString("webhook.message.warnreplace", "Major");
            dto.setLevel(newLevel);
            if (debugMode) log.debug("Level changed: {} -> {}", originalLevel, newLevel);
        }
        
        // 메시지 그룹 설정
        String msgGroup = config.getString(type.getGroupConfigKey(), type.getDefaultGroup());
        dto.setMsgGroup(msgGroup);
        if (debugMode) log.debug("Message group set: {}", msgGroup);
        
        return dto;
    }
    
    /**
     * 가공 히스토리 반환
     */
    public MessageProcessingHistory getLastProcessingHistory() {
        return history;
    }
}
