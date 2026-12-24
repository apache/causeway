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
package org.apache.causeway.viewer.graphql.viewer.test.domain.dept;

import java.util.List;
import java.util.stream.Collectors;

import jakarta.inject.Inject;

import org.jspecify.annotations.Nullable;

import org.springframework.stereotype.Repository;

import org.apache.causeway.applib.services.repository.RepositoryService;
import org.apache.causeway.core.mmtestsupport.domain.Archive;

@Repository
public class ArchiveRepository {

    @Inject private RepositoryService repositoryService;

    public Archive create(final String label, final String content, final boolean confidential) {
        Archive archive = new Archive(label, content, confidential);
        repositoryService.persistAndFlush(archive);
        return archive;
    }

    public List<Archive> findAll() {
        return repositoryService.allInstances(Archive.class).stream()
                .collect(Collectors.toList());
    }

    public void removeAll() {
        repositoryService.removeAll(Archive.class);
    }

    public @Nullable Archive findById(final Long id) {
        return repositoryService.allInstances(Archive.class).stream()
                .filter(archive -> archive.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

}