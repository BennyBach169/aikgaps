package com.aikgaps.aicgaps;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AicgapsApplication {

	public static void main(String[] args) {
		SpringApplication.run(AicgapsApplication.class, args);
	}

}
