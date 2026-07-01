package com.therapy.earsforyou;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EarsforyouApplication {

	public static void main(String[] args) {
		SpringApplication.run(EarsforyouApplication.class, args);
	}

}
