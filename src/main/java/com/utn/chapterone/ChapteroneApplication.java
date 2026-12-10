package com.utn.chapterone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class ChapteroneApplication {

	public static void main(String[] args) {
		SpringApplication.run(ChapteroneApplication.class, args);
	}

}
