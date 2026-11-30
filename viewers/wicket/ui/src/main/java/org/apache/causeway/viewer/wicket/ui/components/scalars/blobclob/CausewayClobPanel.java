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
package org.apache.causeway.viewer.wicket.ui.components.scalars.blobclob;


import java.nio.charset.StandardCharsets;
import java.util.List;

import org.apache.wicket.markup.html.form.upload.FileUpload;
import org.apache.wicket.model.IModel;
import org.apache.wicket.request.resource.IResource;

import org.apache.causeway.applib.value.Clob;
import org.apache.causeway.viewer.wicket.model.models.FileUploadModels;
import org.apache.causeway.viewer.wicket.model.models.ScalarModel;
import org.apache.causeway.viewer.wicket.ui.util.Wkt;

/**
 * Panel for rendering scalars of type {@link Clob}.
 *
 * <p>
 *    TODO: for now, this only handles {@link Clob}s encoded as UTF-8.
 *    One option might be to 'guess' the character encoding, eg akin to cpdetector?
 * </p>
 */
public class CausewayClobPanel extends CausewayBlobOrClobPanelAbstract<Clob> {

    private static final long serialVersionUID = 1L;

    public CausewayClobPanel(final String id, final ScalarModel model) {
        super(id, model, Clob.class);
    }

    @Override
    protected IModel<List<FileUpload>> fileUploadModel() {
        return FileUploadModels.clob(scalarModel(), StandardCharsets.UTF_8);
    }

    @Override
    protected IResource newResource(final Clob clob) {
        return downloadResourceFor(clob);
    }

    /**
     * The resource served by this panel's download link (visible for testing).
     */
    static IResource downloadResourceFor(final Clob clob) {
    	var blob = clob.toBlobUtf8();
    	return Wkt.byteArrayResourceNoCache(blob.mimeType().getBaseType(), blob.bytes(), blob.name());
    	//[CAUSEWAY-3958] has issues with CSV files
        //return new CharSequenceResource(clob.mimeType().getBaseType(), clob.chars(), clob.name());
    }

}
