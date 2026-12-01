// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

/*
 * Run locally (from the keystone/ folder):
 *   mvn spring-boot:run
 *
 * Watch mode (recompiles on any change under src/main, DevTools restarts the app; pom.xml changes restart fully):
 *   ./dev.sh
 *   PORT=9090 POLL_SECONDS=2 ./dev.sh
 *
 * The FedJVM site is static and lives at https://FedJVM.github.io (source in ../site-src, built by ../scripts/build_site.py).
 * Its live demo calls this server from the browser, so keep it on http://localhost:8080 and list the site under
 * keystone.site.allowed-origins (https://FedJVM.github.io and local hosts are allowed by default).
 *   Live demo:                            https://FedJVM.github.io/site/keystone/demo/
 *   Swagger UI:                           http://localhost:8080/swagger-ui/index.html
 *   OpenAPI spec (JSON):                  http://localhost:8080/v3/api-docs
 *
 * Or build and run the jar:
 *   mvn package -DskipTests
 *   java --enable-preview --add-modules jdk.incubator.vector -XX:+UseCompactObjectHeaders \
 *        -jar target/keystone-federated-engine-2.4.1.jar
 *
 * Production secrets (override the development defaults in application.yml):
 *   KEYSTONE_SIGNING_SECRET=... KEYSTONE_OPERATOR_KEY=... mvn spring-boot:run
 */
package com.keystone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class KeystoneApplication {
    public static void main(String[] args) {
        SpringApplication.run(KeystoneApplication.class, args);
    }
}
