package com.bookshelf.bookshelfapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BookshelfapiApplication {

	public static void main(String[] args) {
		SpringApplication.run(BookshelfapiApplication.class, args);
	}
}
