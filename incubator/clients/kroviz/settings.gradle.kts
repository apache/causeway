//
//  Licensed to the Apache Software Foundation (ASF) under one
//  or more contributor license agreements.  See the NOTICE file
//  distributed with this work for additional information
//  regarding copyright ownership.  The ASF licenses this file
//  to you under the Apache License, Version 2.0 (the
//  "License"); you may not use this file except in compliance
//  with the License.  You may obtain a copy of the License at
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


pluginManagement {
    repositories {
        mavenCentral()
        maven { url = uri("https://plugins.gradle.org/m2/") }
        mavenLocal()
    }
    resolutionStrategy {
        eachPlugin {
            when {
                requested.id.id == "kotlinx-serialization" -> useModule("org.jetbrains.kotlin:kotlin-serialization:${requested.version}")
            }
        }
    }
}
rootProject.name = "kroviz"

// The kroviz client is split by concern, not by target:
//
//   :kvision    the KVision based Kotlin/JS user interface (the primary web client)
//   :model      platform independent RESTful Objects DTO layer (JS *and* JVM), so
//               that it can be reused by other front ends, e.g. a Vaadin client
//   :vaadin     (placeholder) Vaadin based JVM client, reusing the JVM target of
//               ':model'
//   :snapshots  recorded RESTful Objects responses, shared by the test suites of
//               the other modules
//
// The root project is a pure aggregator; the shared repository configuration
// lives in the root 'build.gradle.kts'.
include(":kvision")
include(":vaadin")
include(":client")
include(":model")
include(":snapshots")
