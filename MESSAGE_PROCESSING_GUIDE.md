# 메시지 가공 시스템 리팩토링 완료

## 📋 **개선 사항 요약**

### **1. 통합 메시지 가공 클래스 (MessageProcessor)**
- 공통 로직과 타입별 특화 로직을 하나의 클래스에서 관리
- 각 Receiver의 중복 코드 제거
- 가공 규칙 변경 시 한 곳에서만 수정하면 됨

### **2. 가공 히스토리 추적 (MessageProcessingHistory)**
- 원본 → 최종 결과 변환 과정을 단계별로 추적
- 각 단계별 변경사항을 상세히 기록
- 간단한 요약 로그와 상세 디버그 로그 제공

### **3. 디버그 모드 지원**
- `config.properties`에서 디버그 모드 설정 가능
- 각 단계별 변환 내용을 상세히 로깅
- 문제 발생 시 빠른 원인 파악 가능

## 🔧 **설정 옵션**

### **config.properties 새로운 설정값**
```properties
# 디버그 모드 활성화 (상세한 변환 과정 로깅)
webhook.debug.enabled=false

# 기본 히스토리 로깅 활성화 (간단한 요약 로그)
webhook.logging.history=true
```

## 📊 **로깅 예시**

### **기본 모드 (webhook.logging.history=true)**
```
INFO  - Message processed [INFRA]: [Warning|server-01|null|CPU usage high] -> [Major|server-01|WHATAP_INFRA|CPU usage high]
```

### **디버그 모드 (webhook.debug.enabled=true)**
```
DEBUG - === Message Processing Started ===
DEBUG - Type: INFRA
DEBUG - Original DTO: WebhookDto(level=Warning, oname=server-01, message=CPU usage high@server-01, ...)

DEBUG - Step 1: Initial State (2024-09-17 10:30:15.123)
DEBUG -   Level:Warning, Oname:server-01, Message:CPU usage high@server-01, MsgGroup:null

DEBUG - Step 2: Common Pre-Processing (2024-09-17 10:30:15.124)
DEBUG -   Level:Warning, Oname:server-01, Message:CPU usage high@server-01, MsgGroup:null
DEBUG -     No changes

DEBUG - Step 3: Type-Specific Processing (2024-09-17 10:30:15.125)
DEBUG -   Level:Warning, Oname:server-01, Message:CPU usage high, MsgGroup:null
DEBUG -     Changes: Message: CPU usage high@server-01 -> CPU usage high

DEBUG - Step 4: Common Post-Processing (2024-09-17 10:30:15.126)
DEBUG -   Level:Major, Oname:server-01, Message:CPU usage high, MsgGroup:WHATAP_INFRA
DEBUG -     Changes: Level: Warning -> Major, MsgGroup: null -> WHATAP_INFRA

DEBUG - Final DTO: WebhookDto(level=Major, oname=server-01, message=CPU usage high, msgGroup=WHATAP_INFRA, ...)
DEBUG - === Message Processing Completed ===
```

## 🎯 **타입별 가공 로직**

### **INFRA, APM, DB (기본 분리자 처리)**
- Null 값 처리
- 빈 메시지 → 타이틀로 대체
- `@` 기호로 메시지와 라벨 분리
- Warning → Major 변경
- 제품별 그룹 설정

### **K8S, APM_POD (고급 분리자 처리)**
- 기본 처리 + 추가 로직
- 라벨 트리밍: `pod-name-12345` → `pod`
- 분리자가 없어도 oname 가공 처리

## 🚀 **사용법**

### **디버그 모드 활성화**
```properties
# config.properties에서 설정
webhook.debug.enabled=true
```

### **특정 타입의 가공 히스토리 확인**
```java
MessageProcessor processor = new MessageProcessor();
WebhookDto result = processor.processMessage(dto, ProcessingType.K8S);

// 마지막 가공 히스토리 조회
MessageProcessingHistory history = processor.getLastProcessingHistory();
String summary = history.getProcessingSummary();
log.info("Processing Summary: {}", summary);
```

## 📈 **장점**

1. **중앙 집중 관리**: 모든 가공 로직이 한 곳에 집중
2. **변경점 추적 용이**: 상세한 히스토리 로깅으로 문제 파악 쉬움
3. **유지보수성 향상**: 코드 중복 제거로 수정 작업 간소화
4. **디버깅 편의성**: 디버그 모드로 실시간 변환 과정 확인
5. **확장성**: 새로운 처리 타입 추가 시 enum과 메소드만 추가하면 됨

## 🔍 **트러블슈팅**

### **가공 결과가 예상과 다를 때**
1. `webhook.debug.enabled=true` 설정
2. 로그에서 각 단계별 변환 과정 확인
3. 설정값 검증 (`webhook.message.seperator`, `webhook.message.warnreplace` 등)

### **히스토리 로그가 너무 많을 때**
```properties
webhook.debug.enabled=false
webhook.logging.history=false  # 모든 로깅 비활성화
```
