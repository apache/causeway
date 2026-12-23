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
plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
}

// Shared, platform independent client layer (JS *and* JVM), built on the RO
// transfer objects of ':model'.  It contains:
//
//   client/vm         view models (ObjectVM, PropertyVM, ActionVM, ...) and the
//                     decoders that turn RO representations into them
//   client/transport  a thin HTTP/JSON transport abstraction with per-target
//                     implementations (the Vaadin JVM client supplies one; the
//                     KVision client still uses its own XHR based transport)
//   client            RestfulClient - the facade the front ends use to talk to
//                     the Apache Causeway backend
//
// Deliberately free of any UI toolkit.  The next planned step is to extract
// the remaining KVision independent code (handler/**, core/aggregator/**,
// core/model/**, to/bs/**) into this project as well.
val serializationVersion = "1.7.3"
val junitVersion = "5.11.4"
val junitPlatformVersion = "1.11.4"

kotlin {
    js(IR) {
        nodejs()
    }
    jvm {
        testRuns["test"].executionTask.configure {
            useJUnitPlatform()
        }
    }
    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(project(":model"))
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:$serializationVersion")
            }
        }
        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
            }
        }
        val jvmTest by getting {
            dependencies {
                implementation(project(":snapshots"))
                implementation("org.junit.jupiter:junit-jupiter:$junitVersion")
                runtimeOnly("org.junit.platform:junit-platform-launcher:$junitPlatformVersion")
            }
        }
    }
}