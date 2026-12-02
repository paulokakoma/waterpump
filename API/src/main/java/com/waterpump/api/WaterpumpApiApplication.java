package com.waterpump.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class WaterpumpApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(WaterpumpApiApplication.class, args);
	}

}
