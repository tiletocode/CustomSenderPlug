package com.hdr.customsenderplug;

import java.util.Arrays;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.hdr.customsenderplug.receiver.UnifiedWebhookReceiver;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@SpringBootApplication
@EnableScheduling
public class CustomSenderPlugApplication {
	
	@Autowired
    AutowireCapableBeanFactory beanFactory; 

	Config config = Config.getConfig();
	
	// @Bean
	// public ServletRegistrationBean<ReceiverInfra> ReceiverInfraServletRegistrationBean() {
	// 	log.info("Config file \n" + config.toString());
		
	// 	ServletRegistrationBean srb = new ServletRegistrationBean();
	// 	final ReceiverInfra servlet = new ReceiverInfra();
	// 	beanFactory.autowireBean(servlet); // <--- The most important part
	// 	srb.setServlet(servlet);
	// 	srb.setUrlMappings(Arrays.asList(config.getString("webhook.server.infra.uri", "/webhook_infra")));
	// 	return srb;
	// }
	@Bean
    public ServletRegistrationBean<UnifiedWebhookReceiver> unifiedWebhookReceiverRegistrationBean() {
		log.info("Config file \n" + config.toString());

        ServletRegistrationBean<UnifiedWebhookReceiver> srb = new ServletRegistrationBean<>();
        final UnifiedWebhookReceiver servlet = new UnifiedWebhookReceiver();
        beanFactory.autowireBean(servlet);
        srb.setServlet(servlet);
        
        // 모든 웹훅 엔드포인트를 통합 리시버에 매핑
        srb.setUrlMappings(Arrays.asList(
            config.getString("webhook.server.infra.uri", "/webhook_infra"),
            config.getString("webhook.server.apm.uri", "/webhook_apm"),
            config.getString("webhook.server.apmpod.uri", "/webhook_apmpod"),
            config.getString("webhook.server.db.uri", "/webhook_db"),
            config.getString("webhook.server.k8s.uri", "/webhook_k8s")
        ));
        
        log.info("Unified webhook receiver registered with endpoints: {}", srb.getUrlMappings());
        return srb;
    }

	public static void main(String[] args) {
		SpringApplication.run(CustomSenderPlugApplication.class, args);
	}

}
