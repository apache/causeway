/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *       https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.causeway.viewer.webcomponents.sample.htmx.petclinic;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import org.apache.causeway.applib.services.clock.ClockService;
import org.apache.causeway.viewer.webcomponents.htmx.HtmxViewerProperties;
import org.apache.causeway.viewer.webcomponents.sample.petclinic.domain.PetOwner;
import org.apache.causeway.viewer.webcomponents.sample.petclinic.domain.PetOwnerRepository;
import org.apache.causeway.viewer.webcomponents.sample.petclinic.domain.VisitRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        classes = PetClinicHtmxApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PetClinicHtmxApplication_IntegTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @LocalServerPort
    private int port;

    @Autowired
    private PetOwnerRepository ownerRepository;

    @Autowired
    private VisitRepository visitRepository;

    @Autowired
    private ClockService clockService;

    @Autowired
    @Qualifier("loadPetClinicData")
    private ApplicationRunner petClinicDataLoader;

    @Autowired
    private HtmxViewerProperties viewerProperties;

    @Test
    void loadsDeterministicPetclinicFixture() throws Exception {
        final var mary = ownerRepository.findById(PetOwner.MARY_ID);
        final var eduardo = ownerRepository.findById("owner-eduardo");
        final var now = clockService.getClock().nowAsLocalDateTime();

        assertThat(mary).isNotNull();
        assertThat(mary.getName()).isEqualTo("Mary Smith");
        assertThat(mary.getPets()).extracting("id")
                .containsExactlyInAnyOrder("pet-basil", "pet-samantha");
        assertThat(visitRepository.findByPetOwner(mary)).extracting("id")
                .containsExactlyInAnyOrder("visit-basil-checkup", "visit-samantha-vaccine");
        assertThat(ownerRepository.findAll()).hasSize(10).extracting("id").doesNotHaveDuplicates();
        assertThat(eduardo).isNotNull();
        assertThat(eduardo.getPets()).hasSize(6).extracting("id").doesNotHaveDuplicates();
        assertThat(visitRepository.findByPetOwner(eduardo)).hasSize(11).extracting("id").doesNotHaveDuplicates();
        assertThat(visitRepository.findByVisitAtAfter(now)).hasSize(13).extracting("id").doesNotHaveDuplicates();

        petClinicDataLoader.run(null);

        assertThat(ownerRepository.findAll()).hasSize(10);
        assertThat(visitRepository.findByPetOwner(eduardo)).hasSize(11);
        assertThat(visitRepository.findByVisitAtAfter(now)).hasSize(13);
    }

    @Test
    void servesStableShellCanonicalFragmentsAssetsAndWicketComparison() throws Exception {
        final var shell = get("/htmx");
        assertThat(shell.statusCode()).isEqualTo(200);
        final boolean nativeToolkit = nativeToolkit();
        final String csp = shell.headers().firstValue("content-security-policy").orElse("");
        assertThat(csp)
                .contains("default-src 'self'")
                .doesNotContain("'unsafe-inline'");
        if (nativeToolkit) {
            assertThat(csp)
                    .doesNotContain("sha256-")
                    .contains("style-src-attr 'none'");
        } else {
            assertThat(csp)
                    .contains("style-src-attr 'none'")
                    .contains("sha256-0wLqlhzs6Y30XLr3aVbYP1PYgStuEbKPfSQ0hPe+kY4=");
        }
        assertThat(shell.body())
                .contains("<body class=\"causeway-app-shell\" data-testid=\"petclinic-application-shell\">")
                .contains("<cw-menubars>")
                .contains("id=\"causeway-route\"")
                .contains("hx-history-elt")
                .contains("data-navigation-generation=\"0\"")
                .contains("/causeway-htmx/causeway-htmx.mjs")
                .contains("/webjars/htmx.org/2.0.6/dist/htmx.min.js")
                .contains("/webjars/font-awesome/7.3.0/css/all.min.css")
                .contains("data-causeway-component-toolkit=\"" + (nativeToolkit ? "native" : "vaadin") + "\"")
                .contains("data-causeway-presentation=\"" + (nativeToolkit ? "native" : "vaadin") + "\"")
                .contains("data-causeway-action-buttons=\"" + (nativeToolkit ? "native" : "vaadin") + "\"")
                .contains("data-causeway-reference-widgets=\"" + (nativeToolkit ? "native" : "vaadin") + "\"")
                .contains("data-causeway-field-families=\"" + (nativeToolkit ? "" : "basic,numeric,local-temporal") + "\"")
                .contains("Compare Wicket viewer");

        assertResourcePage(
                "/htmx/object/petclinic.PetOwner/s_owner-mary",
                "petclinic.PetOwner",
                "s_owner-mary",
                "petclinic-owner-page");
        assertThat(get("/htmx/object/petclinic.PetOwner/s_owner-mary").body())
                .contains("<cw-row>")
                .contains("<cw-column span=\"12\">")
                .contains("<cw-tabgroup name=\"Owner information\"")
                .contains("<cw-tab name=\"Identity\" selected>")
                .contains("<cw-fieldset name=\"Identity\" class=\"petclinic-card\">")
                .contains("<cw-tab name=\"Metadata\">")
                .contains("<cw-metadata data-testid=\"petclinic-owner-metadata\"></cw-metadata>")
                .doesNotContain("Layout help")
                .contains("<cw-action id=\"updateName\" named=\"Change the owner's name\" prompt-style=\"INLINE\"")
                .contains("<cw-parameter id=\"name\"")
                .contains("named=\"Owner's full name\"")
                .contains("<cw-action id=\"addPet\" named=\"Register a pet\" prompt-style=\"DIALOG_SIDEBAR\"")
                .contains("<cw-action id=\"removePet\"></cw-action>")
                .contains("<cw-preview>")
                .contains("<cw-action id=\"clearNotes\" named=\"Clear pet notes\"></cw-action>")
                .contains("<cw-collection id=\"visits\" named=\"Pet visits\" active paged=\"10\">")
                .contains("<cw-action id=\"bookVisit\" prompt-style=\"DIALOG_MODAL\">")
                .contains("<cw-parameter id=\"visitDate\" min=\"tomorrow\"></cw-parameter>")
                .contains("<cw-parameter id=\"visitTime\" min=\"08:00\" max=\"17:00\"></cw-parameter>")
                .contains("<cw-action id=\"allOwners\" named=\"Show all owners\"></cw-action>")
                .contains("<cw-unreferenced-actions data-testid=\"petclinic-owner-unreferenced-actions\"></cw-unreferenced-actions>")
                .contains("<cw-action id=\"relatedOwners\"")
                .contains("<cw-standalone-collection named=\"Related owners\"")
                .contains("<cw-action-results class=\"petclinic-card\" data-testid=\"petclinic-action-results\" hidden></cw-action-results>");
        final var collectionPresentation = get("/htmx/_collection-presentations/petclinic.PetOwner");
        assertThat(collectionPresentation.statusCode()).isEqualTo(200);
        assertThat(collectionPresentation.headers().firstValue("cache-control").orElse(""))
                .contains("no-store");
        assertThat(collectionPresentation.body())
                .contains("<cw-standalone-collection named=\"Pet owners\"")
                .contains("<cw-collection-column id=\"name\" label=\"Owner\">");
        final var visitPreview = get("/htmx/_previews/petclinic.Visit");
        assertThat(visitPreview.statusCode()).isEqualTo(200);
        assertThat(visitPreview.headers().firstValue("cache-control").orElse("")).contains("no-store");
        assertThat(visitPreview.headers().firstValue("x-causeway-preview").orElse(""))
                .isEqualTo("petclinic.Visit");
        assertThat(visitPreview.body())
                .contains("<cw-preview>")
                .contains("<cw-property id=\"reason\" editable>")
                .doesNotContain("<cw-object-header");
        assertThat(get("/htmx/_previews/petclinic.Pet").body())
                .contains("Pet type-default preview")
                .contains("<cw-property id=\"species\"")
                .doesNotContain("<cw-object-header");
        assertThat(get("/htmx/_previews/petclinic.PetOwner").body())
                .contains("Owner preview")
                .contains("<cw-collection id=\"pets\"")
                .doesNotContain("<cw-object-header");
        assertThat(get("/htmx/_previews/petclinic.Missing").statusCode()).isEqualTo(404);
        assertResourcePage(
                "/htmx/object/petclinic.Pet/s_pet-basil",
                "petclinic.Pet",
                "s_pet-basil",
                "petclinic-pet-page");
        assertThat(get("/htmx/object/petclinic.Pet/s_pet-basil").body())
                .contains("<cw-action-results aria-label=\"Pet action results\" presentation-style=\"SIDEBAR\"");
        assertResourcePage(
                "/htmx/object/petclinic.Visit/s_visit-basil-checkup",
                "petclinic.Visit",
                "s_visit-basil-checkup",
                "petclinic-visit-page");
        assertThat(get("/htmx/object/petclinic.Visit/s_visit-basil-checkup").body())
                .contains("<cw-action-results aria-label=\"Visit action results\" presentation-style=\"DIALOG\"");
        assertResourcePage(
                "/htmx/object/petclinic.HomePage/home-fixture",
                "petclinic.HomePage",
                "home-fixture",
                "petclinic-custom-home");

        final var historyRestore = get(
                "/htmx/object/petclinic.PetOwner/s_owner-mary",
                "HX-History-Restore-Request",
                "true");
        assertThat(historyRestore.body())
                .doesNotContain("<!doctype html>")
                .contains("data-page-kind=\"custom\"")
                .contains("data-page-source=\"resource\"")
                .containsOnlyOnce("<cw-object-context");
        assertThat(historyRestore.headers().firstValue("hx-push-url")).isEmpty();

        assertThat(get("/causeway-htmx/causeway-htmx.mjs").statusCode()).isEqualTo(200);
        assertThat(get("/causeway-webcomponents/component-styles.css").statusCode()).isEqualTo(200);
        assertThat(get("/causeway-webcomponents/theme.css").statusCode()).isEqualTo(200);
        assertThat(get("/css/application.css").body())
                .contains(".petclinic-object-heading {")
                .contains("gap: var(--causeway-space-5);")
                .contains(".petclinic-object-heading > cw-object-header {")
                .contains(".petclinic-object-heading .causeway-object-header {");
        assertThat(get("/webjars/htmx.org/2.0.6/dist/htmx.min.js").statusCode()).isEqualTo(200);
        assertThat(get("/webjars/font-awesome/7.3.0/css/all.min.css").statusCode()).isEqualTo(200);
        assertThat(get("/webjars/font-awesome/7.3.0/webfonts/fa-solid-900.woff2").statusCode()).isEqualTo(200);

        final var wicket = getWithoutRedirect("/wicket/");
        assertThat(wicket.statusCode()).isIn(200, 302);
        if (wicket.statusCode() == 302) {
            final var location = wicket.headers().firstValue("location").orElseThrow();
            assertThat(wicket.uri().resolve(location)).isEqualTo(uri("/wicket/signin"));
        }
    }

    @Test
    void reloadsChangedRegisteredPageAndRejectsInvalidCurrentContent() throws Exception {
        assertThat(viewerProperties.getResourcePageMode())
                .isEqualTo(HtmxViewerProperties.ResourcePageMode.RELOAD);
        final var resource = getClass().getClassLoader().getResource(
                "META-INF/causeway/webcomponents/pages/petclinic.PetOwner.html");
        assertThat(resource).isNotNull();
        assertThat(resource.getProtocol()).isEqualTo("file");
        final var path = Path.of(resource.toURI());
        final var original = Files.readAllBytes(path);
        final var marker = "<p data-reload-verification>current classpath content</p>";
        final var replacement = """
                <section data-route-state="loading" data-page-kind="custom" data-page-source="resource" data-testid="causeway-route-page">
                  <cw-object-context logical-type="{{causeway.logicalType}}" object-id="{{causeway.objectId}}">
                    %s
                    <cw-interaction-controller data-causeway-route-interactions></cw-interaction-controller>
                  </cw-object-context>
                </section>
                """.formatted(marker);
        try {
            Files.writeString(path, replacement, StandardCharsets.UTF_8);
            final var changed = get("/htmx/object/petclinic.PetOwner/s_owner-mary");
            assertThat(changed.statusCode()).isEqualTo(200);
            assertThat(changed.body())
                    .contains(marker)
                    .doesNotContain("petclinic-owner-page");

            Files.write(path, new byte[0]);
            final var invalid = get("/htmx/object/petclinic.PetOwner/s_owner-mary");
            assertThat(invalid.statusCode()).isEqualTo(500);
            assertThat(invalid.body())
                    .doesNotContain(marker)
                    .doesNotContain("petclinic-owner-page")
                    .doesNotContain(path.toString());
        } finally {
            Files.write(path, original);
        }
        assertThat(get("/htmx/object/petclinic.PetOwner/s_owner-mary").body())
                .contains("petclinic-owner-page")
                .doesNotContain(marker);
    }

    @Test
    void reloadsChangedCollectionPresentationAndRejectsInvalidCurrentContent() throws Exception {
        final var resource = getClass().getClassLoader().getResource(
                "META-INF/causeway/webcomponents/collections/petclinic.PetOwner.html");
        assertThat(resource).isNotNull();
        assertThat(resource.getProtocol()).isEqualTo("file");
        final var path = Path.of(resource.toURI());
        final var original = Files.readAllBytes(path);
        final var marker = "<cw-standalone-collection named=\"Reloaded owners\"></cw-standalone-collection>";
        try {
            Files.writeString(path, marker, StandardCharsets.UTF_8);
            assertThat(get("/htmx/_collection-presentations/petclinic.PetOwner").body()).isEqualTo(marker);
            Files.write(path, new byte[0]);
            final var invalid = get("/htmx/_collection-presentations/petclinic.PetOwner");
            assertThat(invalid.statusCode()).isEqualTo(500);
            assertThat(invalid.body()).doesNotContain(marker, path.toString());
        } finally {
            Files.write(path, original);
        }
        assertThat(get("/htmx/_collection-presentations/petclinic.PetOwner").body())
                .contains("named=\"Pet owners\"")
                .doesNotContain("Reloaded owners");
    }

    @Test
    void reloadsChangedPreviewAndRejectsInvalidCurrentContent() throws Exception {
        final var resource = getClass().getClassLoader().getResource(
                "META-INF/causeway/webcomponents/previews/petclinic.Visit.html");
        assertThat(resource).isNotNull();
        assertThat(resource.getProtocol()).isEqualTo("file");
        final var path = Path.of(resource.toURI());
        final var original = Files.readAllBytes(path);
        final var marker = "<cw-preview><p>Reloaded preview</p></cw-preview>";
        try {
            Files.writeString(path, marker, StandardCharsets.UTF_8);
            assertThat(get("/htmx/_previews/petclinic.Visit").body()).isEqualTo(marker);
            Files.write(path, new byte[0]);
            final var invalid = get("/htmx/_previews/petclinic.Visit");
            assertThat(invalid.statusCode()).isEqualTo(500);
            assertThat(invalid.body()).doesNotContain(marker, path.toString());
        } finally {
            Files.write(path, original);
        }
        assertThat(get("/htmx/_previews/petclinic.Visit").body())
                .contains("Visit preview")
                .doesNotContain("Reloaded preview");
    }

    @Test
    void packagesHtmlPagesAndRetainsLayoutFallbackResources() throws Exception {
        final var loader = getClass().getClassLoader();
        for (final var name : java.util.List.of(
                "petclinic.HomePage.html",
                "petclinic.PetOwner.html",
                "petclinic.Pet.html",
                "petclinic.Visit.html")) {
            final var path = "META-INF/causeway/webcomponents/pages/" + name;
            final var resource = loader.getResource(path);
            assertThat(resource).as(path).isNotNull();
            final String html;
            try (var input = resource.openStream()) {
                html = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }
            assertThat(html)
                    .contains("<cw-object-header")
                    .contains("<cw-object-context logical-type=\"{{causeway.logicalType}}\" object-id=\"{{causeway.objectId}}\"")
                    .containsOnlyOnce("<cw-object-context")
                    .containsOnlyOnce("<cw-interaction-controller data-causeway-route-interactions>")
                    .contains("data-testid=\"causeway-route-page\"")
                    .doesNotContain("<script", " style=", " onclick=", "<vaadin-");
            if (!name.equals("petclinic.HomePage.html")) {
                assertThat(html).contains("<cw-breadcrumbs data-testid=\"petclinic-breadcrumbs\"");
            }
        }
        final var collectionPath = "META-INF/causeway/webcomponents/collections/petclinic.PetOwner.html";
        final var collectionResource = loader.getResource(collectionPath);
        assertThat(collectionResource).as(collectionPath).isNotNull();
        try (var input = collectionResource.openStream()) {
            assertThat(new String(input.readAllBytes(), StandardCharsets.UTF_8))
                    .contains("<cw-standalone-collection named=\"Pet owners\"")
                    .contains("<cw-collection-column id=\"name\"")
                    .doesNotContain("<script", " style=", " onclick=", "<vaadin-");
        }
        for (final var name : java.util.List.of(
                "petclinic.Pet.html",
                "petclinic.PetOwner.html",
                "petclinic.Visit.html")) {
            final var previewPath = "META-INF/causeway/webcomponents/previews/" + name;
            final var previewResource = loader.getResource(previewPath);
            assertThat(previewResource).as(previewPath).isNotNull();
            try (var input = previewResource.openStream()) {
                assertThat(new String(input.readAllBytes(), StandardCharsets.UTF_8))
                        .contains("<cw-preview>")
                        .contains("<cw-property")
                        .doesNotContain("<script", " style=", " onclick=", "<vaadin-");
            }
        }
        final String ownerHtml;
        try (var input = loader.getResource(
                "META-INF/causeway/webcomponents/pages/petclinic.PetOwner.html").openStream()) {
            ownerHtml = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertThat(ownerHtml)
                .contains("<div class=\"petclinic-object-heading\">\n    <cw-object-header></cw-object-header>\n    <div class=\"petclinic-page-toolbar\" aria-label=\"Owner actions\">\n<!--\n      <cw-action id=\"allOwners\"")
                .contains("<cw-property id=\"name\" named=\"Full name\">")
                .contains("<cw-action id=\"updateName\"")
                .contains("named=\"Owner's full name\"")
                .contains("description-as=\"tooltip\"")
                .contains("<cw-parameter id=\"name\"\n                          named=\"Pet name\"")
                .contains("<cw-parameter id=\"visitDate\" min=\"tomorrow\"></cw-parameter>")
                .contains("<cw-parameter id=\"visitTime\" min=\"08:00\" max=\"17:00\"></cw-parameter>")
                .contains("<cw-parameter id=\"reason\"")
                .contains("named=\"Reason for visit\"")
                .contains("multi-line=\"3\"")
                .doesNotContain("<cw-parameter id=\"species\"", "<cw-action id=\"removePet\">\n            <cw-parameter")
                .contains("id=\"knownAs\" editable")
                .contains("described-as=\"The familiar or preferred name used by this owner.\"")
                .contains("id=\"notes\" editable multi-line=\"5\"")
                .contains("id=\"lastVisit\" editable label-position=\"TOP\"")
                .contains("<cw-row data-testid=\"petclinic-owner-macro-layout\">")
                .contains("<cw-column span=\"4\" data-testid=\"petclinic-owner-details\">")
                .contains("<cw-column span=\"8\" data-testid=\"petclinic-owner-collections\">")
                .contains("<cw-collection id=\"pets\" class=\"petclinic-card\" named=\"Pets\" active paged=\"5\" sortable filterable>")
                .contains("<cw-action id=\"addPet\"")
                .contains("<cw-action id=\"removePet\"")
                .contains("<cw-unreferenced-actions data-testid=\"petclinic-owner-unreferenced-actions\"")
                .contains("<cw-action id=\"bookVisit\"")
                .contains("<cw-fieldset name=\"Agreement\" class=\"petclinic-card petclinic-agreement-card\">")
                .doesNotContain("petclinic-object-grid", "petclinic-object-details", "petclinic-object-collections",
                        "petclinic-owner-pets-heading", "petclinic-owner-visits-heading",
                        "petclinic-associated-actions", "petclinic-member-composition", " offset=", " size=");
        final String homeHtml;
        try (var input = loader.getResource(
                "META-INF/causeway/webcomponents/pages/petclinic.HomePage.html").openStream()) {
            homeHtml = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertThat(homeHtml)
                .contains("<cw-collection id=\"futureVisits\" named=\"Next appointments\" active paged=\"10\" filterable>")
                .contains("<cw-collection id=\"petOwners\" label=\"Pet owners\" active paged=\"5\" sortable filterable>")
                .doesNotContain("id=\"petOwners\" named=", "id=\"petOwners\" described-as=", " offset=", " size=");
        assertThat(ownerHtml.indexOf("id=\"addPet\""))
                .isLessThan(ownerHtml.indexOf("id=\"removePet\""));
        assertThat(get("/META-INF/causeway/webcomponents/pages/petclinic.PetOwner.html").statusCode())
                .isEqualTo(404);
        assertThat(get("/META-INF/causeway/webcomponents/shells/htmx.html").statusCode())
                .isEqualTo(404);
        assertThat(get("/petclinic.PetOwner.html").statusCode()).isEqualTo(404);
        assertThat(loader.getResource(
                "org/apache/causeway/viewer/webcomponents/sample/petclinic/domain/PetOwner.layout.xml"))
                .isNotNull();
        assertThat(loader.getResource(
                "org/apache/causeway/viewer/webcomponents/sample/petclinic/domain/PetOwner#pets.columnOrder.txt"))
                .isNotNull();
        assertThat(loader.getResource("menubars.layout.xml")).isNotNull();
        assertThatThrownBy(() -> Class.forName(
                "org.apache.causeway.viewer.webcomponents.sample.htmx.petclinic.PetClinicHomeFragmentFactory"))
                .isInstanceOf(ClassNotFoundException.class);
    }

    @Test
    void exposesObjectHomeEffectiveMenusAndEffectiveGrid() throws Exception {
        final var application = graphQL("""
                query PetClinicApplicationEntry {
                  rich {
                    application {
                      home {
                        kind
                        logicalTypeName
                        object {
                          __typename
                          ... on rich__petclinic_HomePage {
                            _meta { id logicalTypeName title }
                          }
                        }
                      }
                      menuBars { href mediaType formatVersion generation cacheControl }
                      issues { code message }
                    }
                  }
                }
                """);
        assertNoGraphQLErrors(application);
        assertThat(application.at("/data/rich/application/home/kind").asString()).isEqualTo("OBJECT");
        assertThat(application.at("/data/rich/application/home/logicalTypeName").asString()).isEqualTo("petclinic.HomePage");
        assertThat(application.at("/data/rich/application/home/object/_meta/title").asString())
                .contains("10 pet owners", "13 upcoming visits");
        final var homeId = application.at("/data/rich/application/home/object/_meta/id").asString();
        final var ownerWindow = graphQL("""
                query PetClinicOwnerWindow {
                  rich {
                    petclinic_HomePage(object: {id: "%s"}) {
                      petOwners {
                        window(search: "mary", sortBy: "name", sortDirection: DESCENDING, size: 2) {
                          totalCount ordering sortableMembers searchSupported searchPrompt
                          rows { name { get } }
                        }
                      }
                      futureVisits {
                        window(search: "vaccination", size: 5) {
                          totalCount searchSupported searchPrompt
                          rows { reason { get } }
                        }
                      }
                    }
                  }
                }
                """.formatted(homeId));
        assertNoGraphQLErrors(ownerWindow);
        assertThat(ownerWindow.at("/data/rich/petclinic_HomePage/petOwners/window/totalCount").asInt()).isEqualTo(1);
        assertThat(ownerWindow.at("/data/rich/petclinic_HomePage/petOwners/window/ordering").asString())
                .isEqualTo("REQUESTED");
        assertThat(ownerWindow.at("/data/rich/petclinic_HomePage/petOwners/window/searchSupported").asBoolean()).isTrue();
        assertThat(ownerWindow.at("/data/rich/petclinic_HomePage/petOwners/window/searchPrompt").asString())
                .isEqualTo("Search owner names");
        assertThat(ownerWindow.at("/data/rich/petclinic_HomePage/petOwners/window/sortableMembers").toString())
                .contains("\"name\"");
        assertThat(ownerWindow.at("/data/rich/petclinic_HomePage/petOwners/window/rows/0/name/get").asString())
                .isEqualTo("Mary Smith");
        assertThat(ownerWindow.at("/data/rich/petclinic_HomePage/futureVisits/window/totalCount").asInt())
                .isEqualTo(2);
        assertThat(ownerWindow.at("/data/rich/petclinic_HomePage/futureVisits/window/searchSupported").asBoolean())
                .isTrue();
        assertThat(ownerWindow.at("/data/rich/petclinic_HomePage/futureVisits/window/searchPrompt").asString())
                .isEqualTo("Search visits");
        assertThat(ownerWindow.at("/data/rich/petclinic_HomePage/futureVisits/window/rows/0/reason/get").asString())
                .isEqualTo("Vaccination");

        final var menuHref = application.at("/data/rich/application/menuBars/href").asString();
        final var menuBars = get(menuHref);
        assertThat(menuBars.statusCode()).isEqualTo(200);
        assertThat(menuBars.headers().firstValue("cache-control").orElse(""))
                .isEqualTo("private, no-store");
        assertThat(menuBars.body())
                .contains("Pet Owners")
                .contains("objectType=\"petclinic.PetOwners\"")
                .contains("objectType=\"petclinic.Visits\"")
                .contains("id=\"count\"")
                .doesNotContain("findByNameExact");

        final var grid = get("/graphql/object/petclinic.PetOwner:s_owner-mary/_meta/grid");
        assertThat(grid.statusCode()).isEqualTo(200);
        assertThat(grid.headers().firstValue("cache-control").orElse(""))
                .isEqualTo("private, no-store");
        assertThat(grid.body())
                .contains("<bs:grid")
                .contains("<cpt:property id=\"notes\" multiLine=\"5\"")
                .contains("<cpt:collection id=\"pets\"")
                .contains("<cpt:action id=\"addPet\"")
                .contains("<cpt:action id=\"removePet\"")
                .contains("<cpt:collection id=\"visits\"")
                .contains("<cpt:action id=\"bookVisit\"");
    }

    @Test
    void exposesPetclinicServiceAndObjectInteractionsThroughRichGraphQL() throws Exception {
        final var service = graphQL("""
                query PetClinicService {
                  rich {
                    petclinic_PetOwners {
                      listAll {
                        hidden disabled
                        metadata { friendlyName description cssClassFa cssClassFaPosition areYouSure promptStyle }
                        invoke { results { _meta { id logicalTypeName title } } }
                      }
                      findByName { hidden disabled }
                      create { hidden disabled metadata { description cssClassFa cssClassFaPosition } }
                    }
                    petclinic_Visits {
                      listUpcoming { hidden disabled invoke { results { _meta { id logicalTypeName title } } } }
                    }
                  }
                }
                """);
        assertNoGraphQLErrors(service);
        assertThat(service.at("/data/rich/petclinic_PetOwners/listAll/invoke/results").size()).isEqualTo(10);
        assertThat(service.at("/data/rich/petclinic_PetOwners/listAll/metadata/description").asString())
                .isEqualTo("Lists every registered pet owner.");
        assertThat(service.at("/data/rich/petclinic_PetOwners/listAll/metadata/cssClassFa").asString())
                .isEqualTo("users");
        assertThat(service.at("/data/rich/petclinic_PetOwners/listAll/metadata/cssClassFaPosition").asString())
                .isEqualTo("LEFT");
        assertThat(service.at("/data/rich/petclinic_PetOwners/listAll/metadata/areYouSure").asBoolean()).isFalse();
        assertThat(service.at("/data/rich/petclinic_PetOwners/listAll/metadata/promptStyle").asString())
                .isEqualTo("DIALOG");
        assertThat(service.at("/data/rich/petclinic_PetOwners/create/metadata/cssClassFa").asString())
                .isEqualTo("user-plus");
        assertThat(service.at("/data/rich/petclinic_Visits/listUpcoming/invoke/results").size()).isEqualTo(13);

        final var owner = graphQL("""
                query PetClinicOwner {
                  rich {
                    petclinic_PetOwner(object: {id: "s_owner-mary"}) {
                      _meta { id logicalTypeName title grid }
                      name { get }
                      pets {
                        metadata { friendlyName description }
                        get { _meta { id logicalTypeName title } }
                        window(search: "cat", size: 5) {
                          totalCount searchSupported searchPrompt
                          rows { name { get } species { get } }
                        }
                      }
                      visits { metadata { friendlyName description } get { _meta { id logicalTypeName title } } }
                      addPet {
                        hidden disabled
                        metadata { friendlyName description cssClassFa cssClassFaPosition promptStyle }
                        params { name { validity datatype } }
                      }
                      updateName { metadata { description cssClassFa cssClassFaPosition promptStyle } }
                      delete { hidden disabled metadata { description cssClassFa cssClassFaPosition areYouSure } }
                      bookVisit { hidden disabled params { pet { default { _meta { id } } } } }
                    }
                  }
                }
                """);
        assertNoGraphQLErrors(owner);
        assertThat(owner.at("/data/rich/petclinic_PetOwner/bookVisit/params/pet/default").isNull()).isTrue();
        assertThat(owner.at("/data/rich/petclinic_PetOwner/name/get").asString()).isEqualTo("Mary Smith");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/pets/metadata/friendlyName").asString()).isEqualTo("Pets");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/pets/metadata/description").asString())
                .isEqualTo("Pets currently registered to this owner.");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/visits/metadata/friendlyName").asString()).isEqualTo("Visits");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/visits/metadata/description").isNull()).isTrue();
        assertThat(owner.at("/data/rich/petclinic_PetOwner/pets/get").size()).isEqualTo(2);
        assertThat(owner.at("/data/rich/petclinic_PetOwner/pets/window/totalCount").asInt()).isEqualTo(1);
        assertThat(owner.at("/data/rich/petclinic_PetOwner/pets/window/searchSupported").asBoolean()).isTrue();
        assertThat(owner.at("/data/rich/petclinic_PetOwner/pets/window/searchPrompt").asString())
                .isEqualTo("Search pets");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/pets/window/rows/0/name/get").asString())
                .isEqualTo("Samantha");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/visits/get").size()).isEqualTo(2);
        assertThat(owner.at("/data/rich/petclinic_PetOwner/addPet/metadata/description").asString())
                .isEqualTo("Adds a pet to this owner's household.");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/addPet/metadata/cssClassFa").asString())
                .isEqualTo("paw");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/addPet/metadata/cssClassFaPosition").asString())
                .isEqualTo("LEFT");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/addPet/metadata/promptStyle").asString())
                .isEqualTo("INLINE");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/updateName/metadata/cssClassFaPosition").asString())
                .isEqualTo("RIGHT");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/updateName/metadata/promptStyle").asString())
                .isEqualTo("INLINE");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/delete/metadata/areYouSure").asBoolean()).isTrue();
        assertThat(owner.at("/data/rich/petclinic_PetOwner/delete/metadata/description").asString())
                .isEqualTo("Deletes this pet owner and their related pets.");
        assertThat(owner.at("/data/rich/petclinic_PetOwner/delete/disabled").asString())
                .isEqualTo("This owner has 2 visits");

        final var eligibleOwner = graphQL("""
                query PetClinicEligibleOwnerDelete {
                  rich {
                    petclinic_PetOwner(object: {id: "s_owner-peter"}) {
                      delete { hidden disabled metadata { areYouSure } }
                    }
                  }
                }
                """);
        assertNoGraphQLErrors(eligibleOwner);
        assertThat(eligibleOwner.at("/data/rich/petclinic_PetOwner/delete/hidden").asBoolean()).isFalse();
        assertThat(eligibleOwner.at("/data/rich/petclinic_PetOwner/delete/disabled").isNull()).isTrue();
        assertThat(eligibleOwner.at("/data/rich/petclinic_PetOwner/delete/metadata/areYouSure").asBoolean()).isTrue();
    }

    @Test
    void exposesNavigableBreadcrumbHierarchyThroughRichGraphQL() throws Exception {
        final var response = graphQL("""
                query PetClinicBreadcrumbs {
                  __type(name: "RichNavigableBreadcrumb") {
                    fields { name type { kind name ofType { kind name } } }
                  }
                  rich {
                    petclinic_PetOwner(object: {id: "s_owner-mary"}) {
                      _meta { breadcrumbs { logicalTypeName id title } }
                    }
                    petclinic_Pet(object: {id: "s_pet-basil"}) {
                      _meta { breadcrumbs { logicalTypeName id title } }
                    }
                    petclinic_Visit(object: {id: "s_visit-basil-checkup"}) {
                      _meta { breadcrumbs { logicalTypeName id title } }
                    }
                  }
                }
                """);
        assertNoGraphQLErrors(response);
        assertThat(response.at("/data/__type/fields"))
                .extracting(node -> node.path("name").asString())
                .containsExactlyInAnyOrder("logicalTypeName", "id", "title", "icon");
        assertThat(response.at("/data/rich/petclinic_PetOwner/_meta/breadcrumbs")).isEmpty();
        assertThat(response.at("/data/rich/petclinic_Pet/_meta/breadcrumbs"))
                .extracting(node -> node.path("logicalTypeName").asString())
                .containsExactly("petclinic.PetOwner");
        assertThat(response.at("/data/rich/petclinic_Pet/_meta/breadcrumbs/0/id").asString())
                .isEqualTo("s_owner-mary");
        assertThat(response.at("/data/rich/petclinic_Visit/_meta/breadcrumbs"))
                .extracting(node -> node.path("logicalTypeName").asString())
                .containsExactly("petclinic.PetOwner", "petclinic.Pet");
        assertThat(response.at("/data/rich/petclinic_Visit/_meta/breadcrumbs/0/title").asString())
                .isEqualTo("Mary Smith (Mary)");
        assertThat(response.at("/data/rich/petclinic_Visit/_meta/breadcrumbs/1/id").asString())
                .isEqualTo("s_pet-basil");
    }

    private void assertResourcePage(
            final String path,
            final String logicalTypeName,
            final String objectId,
            final String testId) throws Exception {
        final var response = get(path, "HX-Request", "true");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("hx-push-url").orElse(""))
                .isEqualTo(path);
        assertThat(response.body())
                .doesNotContain("<!doctype html>")
                .contains("data-page-kind=\"custom\"")
                .contains("data-page-source=\"resource\"")
                .contains("logical-type=\"" + logicalTypeName + "\"")
                .contains("object-id=\"" + objectId + "\"")
                .contains("data-testid=\"" + testId + "\"")
                .containsOnlyOnce("<cw-object-context")
                .containsOnlyOnce("<cw-interaction-controller");
    }

    private JsonNode graphQL(final String query) throws Exception {
        final var request = HttpRequest.newBuilder(uri("/graphql"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        OBJECT_MAPPER.writeValueAsString(java.util.Map.of("query", query)),
                        StandardCharsets.UTF_8))
                .build();
        return OBJECT_MAPPER.readTree(client().send(request, HttpResponse.BodyHandlers.ofString()).body());
    }

    private void assertNoGraphQLErrors(final JsonNode response) {
        assertThat(response.path("errors").isMissingNode() || response.path("errors").isEmpty())
                .as(response.toPrettyString())
                .isTrue();
    }

    private static boolean nativeToolkit() {
        return "native".equalsIgnoreCase(System.getProperty(
                "causeway.viewer.webcomponents.htmx.component-toolkit",
                System.getProperty("causeway.viewer.webcomponents.htmx.editor-toolkit", "vaadin")));
    }

    private HttpResponse<String> get(final String path, final String... header) throws Exception {
        final var builder = HttpRequest.newBuilder(uri(path)).GET();
        if (header.length == 2) {
            builder.header(header[0], header[1]);
        }
        return client().send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> getWithoutRedirect(final String path) throws Exception {
        final var request = HttpRequest.newBuilder(uri(path)).GET().build();
        return HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build()
                .send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpClient client() {
        return HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
    }

    private URI uri(final String path) {
        return URI.create("http://localhost:" + port + path);
    }
}
