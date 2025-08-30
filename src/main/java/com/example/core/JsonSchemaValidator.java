package com.example.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;

import java.util.Set;

public class JsonSchemaValidator {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final JsonSchemaFactory FACTORY =
            JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);

    public static Set<ValidationMessage> validate(String json, JsonNode schemaNode) {
        if (schemaNode == null) return Set.of();
        try {
            JsonSchema schema = FACTORY.getSchema(schemaNode);
            JsonNode instance = MAPPER.readTree(json);
            return schema.validate(instance);
        } catch (Exception e) {
            throw new RuntimeException("Schema validation error", e);
        }
    }
}
