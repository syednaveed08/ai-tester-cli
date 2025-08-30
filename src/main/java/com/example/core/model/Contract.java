package com.example.core.model;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;

public record Contract(
        String name,
        String baseUrl,
        String endpoint,
        String method,
        Auth auth,
        Request request,
        Response response
) {
    public record Auth(String type, String envVar) {
    } // type: "bearer", "basic" (MVP uses bearer)

    public record Request(Map<String, String> headers, JsonNode schema) {
    }

    public record Response(Integer status, JsonNode schema, Map<String, String> headers, Integer negativeStatus) {
    }
}
