package com.hdr.customsenderplug.processor;

import com.hdr.customsenderplug.WebhookDto;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 메시지 가공 과정의 히스토리를 추적하고 로깅하는 클래스
 */
@Slf4j
@Data
public class MessageProcessingHistory {
    
    private WebhookDto originalDto;
    private WebhookDto finalDto;
    private MessageProcessor.ProcessingType processingType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private List<ProcessingStep> steps;
    
    public MessageProcessingHistory() {
        this.steps = new ArrayList<>();
    }
    
    /**
     * 가공 단계를 나타내는 내부 클래스
     */
    @Data
    public static class ProcessingStep {
        private String stepName;
        private LocalDateTime timestamp;
        private WebhookDto dtoSnapshot;
        private String description;
        
        public ProcessingStep(String stepName, WebhookDto dtoSnapshot) {
            this.stepName = stepName;
            this.timestamp = LocalDateTime.now();
            this.dtoSnapshot = copyDto(dtoSnapshot);
            this.description = generateDescription(dtoSnapshot);
        }
        
        /**
         * DTO 복사 (간단한 필드 복사)
         */
        private WebhookDto copyDto(WebhookDto original) {
            WebhookDto copy = new WebhookDto();
            copy.setMetricName(original.getMetricName());
            copy.setPcode(original.getPcode());
            copy.setLevel(original.getLevel());
            copy.setMetricValue(original.getMetricValue());
            copy.setOid(original.getOid());
            copy.setTitle(original.getTitle());
            copy.setMessage(original.getMessage());
            copy.setUuid(original.getUuid());
            copy.setMetricThreshold(original.getMetricThreshold());
            copy.setOname(original.getOname());
            copy.setProjectName(original.getProjectName());
            copy.setStatus(original.getStatus());
            copy.setTime(original.getTime());
            copy.setMsgGroup(original.getMsgGroup());
            return copy;
        }
        
        /**
         * 단계별 변경사항 설명 생성
         */
        private String generateDescription(WebhookDto dto) {
            return String.format("Level:%s, Oname:%s, Message:%s, MsgGroup:%s",
                    dto.getLevel(),
                    dto.getOname(),
                    dto.getMessage() != null && dto.getMessage().length() > 50 
                        ? dto.getMessage().substring(0, 50) + "..." 
                        : dto.getMessage(),
                    dto.getMsgGroup());
        }
    }
    
    /**
     * 가공 처리 시작
     */
    public void startProcessing(WebhookDto originalDto, MessageProcessor.ProcessingType type) {
        this.originalDto = copyDto(originalDto);
        this.processingType = type;
        this.startTime = LocalDateTime.now();
        this.steps.clear();
        
        // 시작 단계 추가
        addStep("Initial State", originalDto);
    }
    
    /**
     * 가공 단계 추가
     */
    public void addStep(String stepName, WebhookDto dto) {
        ProcessingStep step = new ProcessingStep(stepName, dto);
        steps.add(step);
    }
    
    /**
     * 가공 처리 완료
     */
    public void completeProcessing(WebhookDto finalDto) {
        this.finalDto = copyDto(finalDto);
        this.endTime = LocalDateTime.now();
    }
    
    /**
     * 상세 가공 히스토리 로깅 (디버그 모드용)
     */
    public void logProcessingHistory() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
        
        log.debug("=== Message Processing History ===");
        log.debug("Processing Type: {}", processingType.getTypeName());
        log.debug("Start Time: {}", startTime.format(formatter));
        log.debug("End Time: {}", endTime.format(formatter));
        log.debug("Duration: {}ms", java.time.Duration.between(startTime, endTime).toMillis());
        
        log.debug("--- Processing Steps ---");
        for (int i = 0; i < steps.size(); i++) {
            ProcessingStep step = steps.get(i);
            log.debug("Step {}: {} ({})", i + 1, step.getStepName(), step.getTimestamp().format(formatter));
            log.debug("  {}", step.getDescription());
            
            // 이전 단계와 비교하여 변경사항 출력
            if (i > 0) {
                ProcessingStep prevStep = steps.get(i - 1);
                logChanges(prevStep.getDtoSnapshot(), step.getDtoSnapshot());
            }
        }
        
        log.debug("--- Final Changes Summary ---");
        if (!steps.isEmpty()) {
            logChanges(steps.get(0).getDtoSnapshot(), finalDto);
        }
        log.debug("=== End of Processing History ===");
    }
    
    /**
     * 간단한 가공 히스토리 로깅
     */
    public void logSimpleHistory() {
        log.info("Message processed [{}]: {} -> {}", 
                processingType.getTypeName(),
                getSimpleDtoString(originalDto),
                getSimpleDtoString(finalDto));
    }
    
    /**
     * DTO 간의 변경사항 로깅
     */
    private void logChanges(WebhookDto before, WebhookDto after) {
        List<String> changes = new ArrayList<>();
        
        if (!equals(before.getLevel(), after.getLevel())) {
            changes.add(String.format("Level: %s -> %s", before.getLevel(), after.getLevel()));
        }
        if (!equals(before.getOname(), after.getOname())) {
            changes.add(String.format("Oname: %s -> %s", before.getOname(), after.getOname()));
        }
        if (!equals(before.getMessage(), after.getMessage())) {
            String beforeMsg = truncateMessage(before.getMessage());
            String afterMsg = truncateMessage(after.getMessage());
            changes.add(String.format("Message: %s -> %s", beforeMsg, afterMsg));
        }
        if (!equals(before.getMsgGroup(), after.getMsgGroup())) {
            changes.add(String.format("MsgGroup: %s -> %s", before.getMsgGroup(), after.getMsgGroup()));
        }
        
        if (!changes.isEmpty()) {
            log.debug("    Changes: {}", String.join(", ", changes));
        } else {
            log.debug("    No changes");
        }
    }
    
    /**
     * 간단한 DTO 문자열 표현
     */
    private String getSimpleDtoString(WebhookDto dto) {
        return String.format("[%s|%s|%s|%s]",
                dto.getLevel(),
                dto.getOname(),
                truncateMessage(dto.getMessage()),
                dto.getMsgGroup());
    }
    
    /**
     * 메시지 길이 제한
     */
    private String truncateMessage(String message) {
        if (message == null) return "null";
        return message.length() > 30 ? message.substring(0, 30) + "..." : message;
    }
    
    /**
     * Null-safe 비교
     */
    private boolean equals(Object a, Object b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.equals(b);
    }
    
    /**
     * DTO 복사 메소드
     */
    private WebhookDto copyDto(WebhookDto original) {
        WebhookDto copy = new WebhookDto();
        copy.setMetricName(original.getMetricName());
        copy.setPcode(original.getPcode());
        copy.setLevel(original.getLevel());
        copy.setMetricValue(original.getMetricValue());
        copy.setOid(original.getOid());
        copy.setTitle(original.getTitle());
        copy.setMessage(original.getMessage());
        copy.setUuid(original.getUuid());
        copy.setMetricThreshold(original.getMetricThreshold());
        copy.setOname(original.getOname());
        copy.setProjectName(original.getProjectName());
        copy.setStatus(original.getStatus());
        copy.setTime(original.getTime());
        copy.setMsgGroup(original.getMsgGroup());
        return copy;
    }
    
    /**
     * 가공 결과 요약 정보 반환
     */
    public String getProcessingSummary() {
        return String.format("Type: %s, Steps: %d, Duration: %dms, Changes: %s -> %s",
                processingType.getTypeName(),
                steps.size(),
                endTime != null && startTime != null ? 
                    java.time.Duration.between(startTime, endTime).toMillis() : 0,
                getSimpleDtoString(originalDto),
                getSimpleDtoString(finalDto));
    }
}
