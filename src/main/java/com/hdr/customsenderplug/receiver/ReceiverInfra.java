package com.hdr.customsenderplug.receiver;

import java.io.BufferedReader;
import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hdr.customsenderplug.FilePrinter;
import com.hdr.customsenderplug.WebhookDto;
import com.hdr.customsenderplug.processor.MessageProcessor;

import lombok.extern.slf4j.Slf4j;

/**
 * @deprecated 이 클래스는 더 이상 사용되지 않습니다. 
 * UnifiedWebhookReceiver를 사용하세요.
 * 
 * 기존 ReceiverInfra 클래스는 UnifiedWebhookReceiver로 통합되었습니다.
 * 모든 웹훅 처리 로직이 하나의 클래스에서 관리되어 유지보수성이 향상되었습니다.
 */
@Deprecated
@Slf4j
@Service
public class ReceiverInfra extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.setContentType("text/plain");
		response.setCharacterEncoding("UTF-8");
		// 응답 상태를 200(OK)으로 설정
		response.setStatus(HttpServletResponse.SC_OK);
		response.getWriter().write("Webhook Service(INFRA) Running.");
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		StringBuffer jb = new StringBuffer();
		String line = null;
		try {
			BufferedReader reader = request.getReader();
			while ((line = reader.readLine()) != null)
				jb.append(line);
		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
		String requestBody = jb.toString();
		log.info("Received webhook request (INFRA): {}", requestBody);
		
		ObjectMapper om = new ObjectMapper();
		WebhookDto dto = om.readValue(requestBody, WebhookDto.class);

		// 새로운 MessageProcessor를 사용하여 메시지 가공
		MessageProcessor processor = new MessageProcessor();
		WebhookDto processedDto = processor.processMessage(dto, MessageProcessor.ProcessingType.INFRA);
		
		try {
			FilePrinter printer = new FilePrinter();
			printer.printInfra(processedDto);
		} catch (IOException e) {
			log.error("File writing failed in ReceiverInfra: {}", e.getMessage(), e);
			// HTTP 응답은 정상적으로 처리 (파일 쓰기 실패가 webhook 응답에 영향주지 않도록)
		}
	}
}
