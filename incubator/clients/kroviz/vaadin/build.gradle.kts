//
//  Licensed to the Apache Software Foundation (ASF) under one
//  or more contributor license agreements.  See the NOTICE file
//  distributed with this work for additional information
//  regarding copyright ownership.  The ASF licenses this file
//  to you under the Apache License, Version 2.0 (the
//  "License"); you may not use this file except in compliance
//  with the License.  You may obtain a copy of the License at.
//
//        http://www.apache.org/licenses/LICENSE-2.0
//
//  Unless required by applicable law or agreed to in writing,
//  software distributed under the License is distributed on an
//  "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
//  KIND, either express or implied.  See the License for the
//  specific language governing permissions and limitations
//  under the License.
//
plugins {
    kotlin("jvm")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

// Vaadin based JVM client for Apache Causeway.  It is a Spring Boot
// application that renders the RESTful Objects wire format of the
// backend server-side with Vaadin Flow:
//
//   client      JVM transport ([java.net.http.HttpClient]) for the
//               shared RestfulClient of ':client'
//   ui          the Vaadin components (login, layout, object views)
//
// The UI reuses the view models and decoders of ':client' (which
// builds on the ':model' transfer objects); the ':snapshots' fixtures
// are used as test fixtures.  See the README of this module.
val vaadinVersion = "24.9.14"

kotlin {
    // Vaadin 24 requires Java 17+; 21 is used as the target toolchain
    jvmToolchain(21)
}

dependencies {
    implementation(project(":model"))
    implementation(project(":client"))

    // Vaadin + Spring Boot (versions aligned by the dependency
    // management plugin / Spring Boot BOM)
    implementation("com.vaadin:vaadin-spring-boot-starter:$vaadinVersion")
    implementation("com.vaadin:vaadin-core:$vaadinVersion")

    implementation("org.jetbrains.kotlin:kotlin-stdlib")
    implementation("org.jetbrains.kotlin:kotlin-reflect")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation(project(":snapshots"))
    testImplementation(kotlin("test"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
    useJUnitPlatform()
}