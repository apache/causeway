/*
 *  Licensed to the Apache Software Foundation (ASF) under one
 *  or more contributor license agreements.  See the NOTICE file
 *  distributed with this work for additional information
 *  regarding copyright ownership.  The ASF licenses this file
 *  to you under the Apache License, Version 2.0 (the
 *  "License"); you may not use this file except in compliance
 *  with the License.  You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing,
 *  software distributed under the License is distributed on an
 *  "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 *  KIND, either express or implied.  See the License for the
 *  specific language governing permissions and limitations
 *  under the License.
 */
/**
 * Shared sample domain objects for the Causeway viewer test suites (CAUSEWAY-4086).
 *
 * <p>
 *     Consolidates the test domains that were previously duplicated across the viewer
 *     test suites, so each suite can reuse one canonical set instead of carrying its own
 *     copy.  The domain is deliberately the <em>union</em> of what the individual viewers
 *     use: some members exist solely to serve a particular viewer and are noted as such -
 *     for example the graphql collection-windowing instrumentation on {@link Department}
 *     and {@link StaffMember} (the instrumented/configured/hidden collections, the
 *     materialization and department-read counters, the window probe), and the RO-specific
 *     {@link Department.SecondaryKey}.  A viewer that does not use a member simply ignores
 *     it.
 * </p>
 */
package org.apache.causeway.core.mmtestsupport.domain;