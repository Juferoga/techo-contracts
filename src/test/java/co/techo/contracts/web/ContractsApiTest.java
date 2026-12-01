package co.techo.contracts.web;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;

import co.techo.contracts.support.InMemoryOutboxRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ContractsApiTest {

    private static final String PROBLEM = "application/problem+json";

    @Inject
    InMemoryOutboxRepository events;

    @Test
    void exposesHealthAndPrometheusMetrics() {
        given().get("/health").then().statusCode(200).body(equalTo("{\"status\":\"UP\"}"));
        given().get("/metrics").then().statusCode(200)
                .body(containsString("jvm_memory_used_bytes"))
                .body(containsString("\noutbox_published_total"))
                .body(containsString("\noutbox_failed_total"));
    }

    @Test
    void runsTheWholeLeaseLifeThroughHttp() {
        String owner = "propietario." + UUID.randomUUID();
        String buildingId = createBuilding(owner);
        String unitId = createUnit(buildingId, "A-1");
        LocalDate today = LocalDate.now(ZoneId.of("America/Bogota"));
        String leaseId = json().body("""
                        {"unitId":"%s","tenantUserId":"inquilino.demo","rentAmount":900000,"paymentDay":5,
                         "startDate":"%s","endDate":"%s","guarantors":[{"fullName":"Codeudor Ficticio",
                         "documentNumber":"0000000001","phone":"3000000000","email":"codeudor@techo.test"}]}
                        """.formatted(unitId, today.minusYears(1).minusDays(1), today.plusYears(1)))
                .post("/leases").then().statusCode(201)
                .body("status", equalTo("DRAFT"))
                .body("unitCode", equalTo("A-1"))
                .body("ownerUserId", equalTo(owner))
                .body("guarantors.email", contains("codeudor@techo.test"))
                .body("documents", hasSize(0))
                .extract().path("id");
        int eventsBefore = events.all().size();

        given().header("X-Request-Id", "prueba-activacion").header("Remote-User", "admin.demo")
                .post("/leases/{id}/activation", leaseId).then().statusCode(200)
                .header("X-Request-Id", "prueba-activacion")
                .body("status", equalTo("ACTIVE"));
        assertEquals(eventsBefore + 1, events.all().size());
        assertEquals("prueba-activacion", events.all().getLast().requestId());
        given().get("/units/{id}", unitId).then().body("status", equalTo("LEASED"));
        problem(given().post("/leases/{id}/activation", leaseId), 409, "INVALID_STATE_TRANSITION");

        json().body("{\"percentage\":5.2}").put("/ipc-rates/2025").then().statusCode(200)
                .body("year", equalTo(2025));
        given().get("/ipc-rates").then().statusCode(200).body("find { it.year == 2025 }.percentage", equalTo(5.2f));
        json().body("{\"ipcYear\":2025,\"effectiveDate\":\"%s\"}".formatted(today))
                .post("/leases/{id}/rent-increases", leaseId).then().statusCode(201)
                .body("previousAmount", equalTo(900000))
                .body("newAmount", equalTo(946800))
                .body("effectiveDate", equalTo(today.toString()));

        String objectKey = json().body("{\"fileName\":\"contrato.pdf\",\"contentType\":\"application/pdf\"}")
                .post("/leases/{id}/documents/upload-url", leaseId).then().statusCode(200)
                .body("uploadUrl", startsWith("https://files.test.invalid:8443/techo-files/leases/" + leaseId))
                .body("expiresAt", endsWith("-05:00"))
                .extract().path("objectKey");
        String register = "{\"kind\":\"CONTRACT\",\"objectKey\":\"%s\",\"fileName\":\"contrato.pdf\"}"
                .formatted(objectKey);
        String documentId = json().body(register).post("/leases/{id}/documents", leaseId).then().statusCode(201)
                .body("kind", equalTo("CONTRACT"))
                .body("createdAt", endsWith("-05:00"))
                .extract().path("id");
        problem(json().body(register).post("/leases/{id}/documents", leaseId), 409, "CONFLICT");
        given().get("/leases/{id}/documents/{document}/download-url", leaseId, documentId)
                .then().statusCode(200).body("url", containsString(objectKey));
        problem(
                given().get("/leases/{id}/documents/{document}/download-url", UUID.randomUUID(), documentId),
                404, "NOT_FOUND");

        given().queryParam("ownerUserId", owner).queryParam("status", "ACTIVE").get("/leases")
                .then().statusCode(200)
                .body("total", equalTo(1))
                .body("page", equalTo(0))
                .body("size", equalTo(20))
                .body("items.id", contains(leaseId))
                .body("items[0].rentAmount", equalTo(946800));
        given().get("/leases/{id}", leaseId).then()
                .body("documents.id", contains(documentId))
                .body("rentChanges.newAmount", contains(946800));

        json().body("{\"reason\":\"Fin acordado\\nEntrega de llaves\"}").post("/leases/{id}/termination", leaseId)
                .then().statusCode(200).body("status", equalTo("TERMINATED"));
        given().get("/units/{id}", unitId).then().body("status", equalTo("AVAILABLE"));
    }

    @Test
    void managesBuildingsUnitsAndTheirPhotos() {
        String owner = "propietario." + UUID.randomUUID();
        String buildingId = createBuilding(owner);
        json().body(building(owner, "BOSA")).put("/buildings/{id}", buildingId).then().statusCode(200)
                .body("campus", equalTo("BOSA"));
        given().get("/buildings/{id}", buildingId).then().body("campus", equalTo("BOSA"));
        given().queryParam("ownerUserId", owner).queryParam("campus", "BOSA").get("/buildings")
                .then().body("items.id", contains(buildingId));

        String unitId = createUnit(buildingId, "B-1");
        createUnit(buildingId, "B-2");
        problem(json().body(unit(buildingId, "B-1")).post("/units"), 409, "UNIT_CODE_TAKEN");
        problem(json().body(unit(UUID.randomUUID().toString(), "B-9")).post("/units"), 422, "RULE_VIOLATION");
        String changes = """
                {"code":"B-1","type":"STUDIO","areaM2":20,"bedrooms":1,"baseRent":950000,"version":%d}""";
        json().body(changes.formatted(0)).put("/units/{id}", unitId).then().statusCode(200)
                .body("type", equalTo("STUDIO"));
        problem(json().body(changes.formatted(7)).put("/units/{id}", unitId), 409, "VERSION_CONFLICT");
        json().body("{\"status\":\"UNDER_REPAIR\",\"version\":0}").put("/units/{id}/status", unitId)
                .then().statusCode(200).body("status", equalTo("UNDER_REPAIR"));
        problem(json().body("{\"status\":\"LEASED\",\"version\":0}").put("/units/{id}/status", unitId),
                409, "INVALID_STATE_TRANSITION");
        given().queryParam("buildingId", buildingId).queryParam("size", 1).queryParam("page", 1).get("/units")
                .then().body("total", equalTo(2)).body("items.code", contains("B-2"));
        given().queryParam("ownerUserId", owner).queryParam("status", "UNDER_REPAIR")
                .queryParam("type", "STUDIO").queryParam("campus", "BOSA").get("/units")
                .then().body("items.id", contains(unitId));

        String objectKey = json().body("{\"fileName\":\"sala.png\",\"contentType\":\"image/png\"}")
                .post("/units/{id}/photos/upload-url", unitId).then().statusCode(200)
                .body("objectKey", matchesPattern("units/" + unitId + "/[0-9a-f-]{36}\\.png"))
                .extract().path("objectKey");
        String photoId = json().body("{\"objectKey\":\"%s\",\"contentType\":\"image/png\"}".formatted(objectKey))
                .post("/units/{id}/photos", unitId).then().statusCode(201)
                .body("url", startsWith("https://files.test.invalid:8443/"))
                .extract().path("id");
        given().get("/units/{id}", unitId).then()
                .body("buildingName", equalTo("Casa Ficticia"))
                .body("photos.id", contains(photoId));
        given().delete("/units/{id}/photos/{photo}", unitId, photoId).then().statusCode(204);
        given().get("/units/{id}", unitId).then().body("photos", hasSize(0));
        problem(given().delete("/units/{id}/photos/{photo}", unitId, photoId), 404, "NOT_FOUND");
        problem(json().body("{\"fileName\":\"a.pdf\",\"contentType\":\"application/pdf\"}")
                .post("/units/{id}/photos/upload-url", unitId), 400, "VALIDATION_ERROR");
    }

    @Test
    void answersEveryErrorAsAProblemInSpanish() {
        problem(json().body("{}").post("/leases"), 400, "VALIDATION_ERROR")
                .body("errors.field", containsInAnyOrder(
                        "unitId", "tenantUserId", "rentAmount", "paymentDay", "startDate", "endDate", "guarantors"))
                .body("title", equalTo("Solicitud incorrecta"))
                .body("type", equalTo("about:blank"))
                .body("instance", equalTo("/leases"));
        problem(json().body("{\"startDate\":\"ayer\"}").post("/leases"), 400, "VALIDATION_ERROR")
                .body("errors.field", contains("startDate"));
        problem(json().body("{").post("/leases"), 400, "VALIDATION_ERROR");
        problem(json().body("{\"rentAmount\":900000.9}").post("/leases"), 400, "VALIDATION_ERROR")
                .body("errors.field", contains("rentAmount"));
        problem(json().post("/buildings"), 400, "VALIDATION_ERROR");
        problem(json().body("{\"percentage\":5.123}").put("/ipc-rates/2025"), 400, "VALIDATION_ERROR");
        problem(given().queryParam("status", "ROTA").queryParam("buildingId", "1").get("/units"),
                400, "VALIDATION_ERROR").body("errors.field", containsInAnyOrder("status", "buildingId"));
        problem(given().queryParam("size", "500").get("/leases"), 400, "VALIDATION_ERROR");
        problem(given().get("/leases/no-es-uuid"), 404, "NOT_FOUND");
        problem(given().get("/units/{id}", UUID.randomUUID()), 404, "NOT_FOUND");
        problem(given().delete("/buildings"), 405, "METHOD_NOT_ALLOWED");
        problem(given().contentType(ContentType.TEXT).body("x").post("/buildings"), 415, "UNSUPPORTED_MEDIA_TYPE");
    }

    @Test
    void replacesAnInvalidRequestId() {
        given().header("X-Request-Id", "con espacios").get("/health").then()
                .header("X-Request-Id", matchesPattern("[0-9a-f-]{36}"));
    }

    private static ValidatableResponse problem(io.restassured.response.Response response, int status, String code) {
        return response.then()
                .statusCode(status)
                .contentType(PROBLEM)
                .body("status", equalTo(status))
                .body("code", equalTo(code))
                .body("requestId", matchesPattern("[A-Za-z0-9._-]{1,128}"));
    }

    private static RequestSpecification json() {
        return given().contentType(ContentType.JSON);
    }

    private static String building(String owner, String campus) {
        return """
                {"ownerUserId":"%s","name":"Casa Ficticia","address":"Calle Falsa 123","city":"Bogotá",
                 "campus":"%s"}""".formatted(owner, campus);
    }

    private static String unit(String buildingId, String code) {
        return """
                {"buildingId":"%s","code":"%s","type":"ROOM","areaM2":12.5,"bedrooms":1,"baseRent":800000}"""
                .formatted(buildingId, code);
    }

    private static String createBuilding(String owner) {
        return json().body(building(owner, "MACARENA")).post("/buildings").then().statusCode(201)
                .extract().path("id");
    }

    private static String createUnit(String buildingId, String code) {
        return json().body(unit(buildingId, code)).post("/units").then().statusCode(201)
                .body("status", equalTo("AVAILABLE"))
                .extract().path("id");
    }
}
