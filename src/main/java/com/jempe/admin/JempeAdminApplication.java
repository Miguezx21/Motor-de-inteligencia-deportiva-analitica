package com.jempe.admin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de la aplicación Spring Boot. El método main arranca el
 * servidor embebido (Tomcat), el contenedor de Spring y, con él, Flyway, la
 * seguridad y los runners de arranque (como la creación del ADMIN inicial).
 */
@SpringBootApplication
public class JempeAdminApplication {
    public static void main(String[] args) {
        SpringApplication.run(JempeAdminApplication.class, args);
    }
}
