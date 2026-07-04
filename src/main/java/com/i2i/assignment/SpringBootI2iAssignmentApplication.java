package com.i2i.assignment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * In this class I start the whole application. Spring Boot does the heavy
 * lifting: it starts an embedded Tomcat web server on port 8080, so I don't
 * need to install or configure any server myself.
 */
// @SpringBootApplication is three annotations in one: it marks this class as
// the configuration root, turns on auto-configuration (Spring sees the web
// starter on the classpath and sets up Tomcat + JSON for me), and scans this
// package for my other components, like HelloController.
@SpringBootApplication
public class SpringBootI2iAssignmentApplication {

	public static void main(String[] args) {
		// This one line boots everything: it builds the application context,
		// runs the auto-configuration, and starts the web server. After it,
		// the app just sits and listens for requests on port 8080.
		SpringApplication.run(SpringBootI2iAssignmentApplication.class, args);
	}

}
