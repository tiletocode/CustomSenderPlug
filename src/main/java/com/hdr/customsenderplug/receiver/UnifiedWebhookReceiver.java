package com.hdr.customsenderplug.receiver;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hdr.customsenderplug.FilePrinter;
import com.hdr.customsenderplug.WebhookDto;
import com.hdr.customsenderplug.processor.MessageProcessor;
import com.hdr.customsenderplug.processor.MessageProcessor.ProcessingType;

import lombok.extern.slf4j.Slf4j;

/**
 * 통합 웹훅 수신기 - 모든 타입의 웹훅을 하나의 클래스에서 처리
 * URL 경로에 따라 처리 타입을 자동으로 결정
 */
@Slf4j
@Service
public class UnifiedWebhookReceiver extends HttpServlet {
	private static final long serialVersionUID = 1L;

	// URL 경로와 처리 타입 매핑
	private static final Map<String, ProcessingType> URL_TYPE_MAPPING = new HashMap<>();
	private static final Map<String, String> URL_SERVICE_NAME_MAPPING = new HashMap<>();
	
	static {
		URL_TYPE_MAPPING.put("/webhook_infra", ProcessingType.INFRA);
		URL_TYPE_MAPPING.put("/webhook_apm", ProcessingType.APM);
		URL_TYPE_MAPPING.put("/webhook_apmpod", ProcessingType.APM_POD);
		URL_TYPE_MAPPING.put("/webhook_db", ProcessingType.DB);
		URL_TYPE_MAPPING.put("/webhook_k8s", ProcessingType.K8S);
		
		URL_SERVICE_NAME_MAPPING.put("/webhook_infra", "INFRA");
		URL_SERVICE_NAME_MAPPING.put("/webhook_apm", "APM");
		URL_SERVICE_NAME_MAPPING.put("/webhook_apmpod", "APM Pod");
		URL_SERVICE_NAME_MAPPING.put("/webhook_db", "DB");
		URL_SERVICE_NAME_MAPPING.put("/webhook_k8s", "K8S");
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		
		String requestPath = getRequestPath(request);
		String serviceName = URL_SERVICE_NAME_MAPPING.getOrDefault(requestPath, "Unknown");
		
		response.setContentType("text/plain");
		response.setCharacterEncoding("UTF-8");
		response.setStatus(HttpServletResponse.SC_OK);
		response.getWriter().write(String.format("Webhook Service(%s) Running.", serviceName));
		
		log.info("Health check request for service: {} at path: {}", serviceName, requestPath);
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		String requestPath = getRequestPath(request);
		ProcessingType processingType = URL_TYPE_MAPPING.get(requestPath);
		
		if (processingType == null) {
			log.error("Unsupported webhook path: {}", requestPath);
			response.setStatus(HttpServletResponse.SC_NOT_FOUND);
			response.getWriter().write("Unsupported webhook endpoint: " + requestPath);
			return;
		}

		try {
			// 1. JSON 요청 읽기
			String requestBody = readRequestBody(request);
			log.info("Received webhook request ({}): {}", processingType.getTypeName(), requestBody);
			
			// 2. JSON을 DTO로 변환
			ObjectMapper objectMapper = new ObjectMapper();
			WebhookDto dto = objectMapper.readValue(requestBody, WebhookDto.class);

			// 3. 메시지 가공 처리
			MessageProcessor processor = new MessageProcessor();
			WebhookDto processedDto = processor.processMessage(dto, processingType);
			
			// 4. 파일 출력
			FilePrinter filePrinter = new FilePrinter();
			filePrinter.printByType(processedDto, processingType);
			
			// 5. 성공 응답
			response.setStatus(HttpServletResponse.SC_OK);
			response.getWriter().write("Webhook processed successfully");
			
		} catch (Exception e) {
			log.error("Failed to process webhook request for path: {}, error: {}", requestPath, e.getMessage(), e);
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			response.getWriter().write("Internal server error: " + e.getMessage());
		}
	}
	
	/**
	 * 요청 경로 추출
	 */
	private String getRequestPath(HttpServletRequest request) {
		String pathInfo = request.getPathInfo();
		if (pathInfo == null) {
			// PathInfo가 null이면 ServletPath 사용
			return request.getServletPath();
		}
		return pathInfo;
	}
	
	/**
	 * 요청 바디 읽기
	 */
	private String readRequestBody(HttpServletRequest request) throws IOException {
		StringBuilder requestBody = new StringBuilder();
		String line;
		
		try (BufferedReader reader = request.getReader()) {
			while ((line = reader.readLine()) != null) {
				requestBody.append(line);
			}
		}
		
		return requestBody.toString();
	}
	
	/**
	 * 지원되는 엔드포인트 목록 반환
	 */
	public static Map<String, ProcessingType> getSupportedEndpoints() {
		return new HashMap<>(URL_TYPE_MAPPING);
	}
	
	/**
	 * 특정 경로의 처리 타입 조회
	 */
	public static ProcessingType getProcessingType(String path) {
		return URL_TYPE_MAPPING.get(path);
	}
}
