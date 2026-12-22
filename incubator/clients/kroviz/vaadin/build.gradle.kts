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
}

// Placeholder for the Vaadin based client.  It will be a plain Kotlin/JVM
// application that reuses the platform independent RESTful Objects transfer
// objects from ':model' (JVM target); the ':snapshots' fixtures are wired up
// already, so the recorded responses can be used as test fixtures from day one.
//
// TODO: add the Vaadin plugin and the client sources.
dependencies {
    implementation(project(":model"))
    testImplementation(project(":snapshots"))
    testImplementation(kotlin("test"))
}

tasks.withType<Test> {
    useJUnitPlatform()
}