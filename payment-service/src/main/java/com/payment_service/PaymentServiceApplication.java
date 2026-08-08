package com.payment_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;

import com.payment_service.config.MidtransProperties;

@SpringBootApplication(scanBasePackages = { "com.payment_service", "com.common" })
@EnableConfigurationProperties(MidtransProperties.class)
@ConfigurationPropertiesScan("com.common")
@EnableFeignClients 
public class PaymentServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(PaymentServiceApplication.class, args);
	}

}
