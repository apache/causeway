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
// The root project is a pure aggregator: it holds the Gradle wrapper and the shared
// repository configuration only.  The code lives in the sub-projects (see
// settings.gradle.kts):
//
//   :kvision    the KVision based Kotlin/JS user interface (this is what the Maven
//               wrapper pom builds and packages)
//   :model      platform independent RESTful Objects DTO layer (JS *and* JVM),
//               reusable by other front ends
//   :vaadin     (placeholder) Vaadin based JVM client, reusing the JVM target of
//               ':model'
//   :snapshots  recorded RESTful Objects responses, shared by the test suites of
//               the other modules
//
// The build plugins are declared here with 'apply false' so that the sub-projects
// can use them without repeating the versions; applying the same Kotlin plugin
// version from several sub-projects is not supported by the Kotlin Gradle plugin.
plugins {
    val kotlinVersion: String by System.getProperties()
    kotlin("multiplatform") version kotlinVersion apply false
    kotlin("jvm") version kotlinVersion apply false
    kotlin("plugin.serialization") version kotlinVersion apply false
    val kvisionVersion: String by System.getProperties()
    id("io.kvision") version kvisionVersion apply false
}

subprojects {
    repositories {
        maven("https://repository.int.kn/nexus/content/repositories/thirdparty/")
        mavenCentral()
        mavenLocal()
    }
}