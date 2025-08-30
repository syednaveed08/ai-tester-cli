package com.example.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import net.datafaker.Faker;

import java.util.Iterator;
import java.util.Map;

public class BodySynthesizer {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final JsonNodeFactory F = JsonNodeFactory.instance;

    private final Faker faker = new Faker();

    /** Public entry: returns a JSON string for the given request schema. */
    public String synthesize(JsonNode schema) {
        if (schema == null || schema.isMissingNode()) return "{}";
        return synthesizeNode(schema).toString();   // <-- calls the private helper below
    }

    /** ---- Helpers below ---- */

    /** Build an object node from properties/required. */
    private ObjectNode synthesizeObject(JsonNode schema) {
        ObjectNode obj = F.objectNode();
        JsonNode props = schema.get("properties");

        // Fill required fields first
        JsonNode required = schema.get("required");
        if (required != null && required.isArray() && props != null && props.isObject()) {
            for (JsonNode r : required) {
                String name = r.asText();
                JsonNode propSchema = props.get(name);
                if (propSchema != null) obj.set(name, synthesizeNode(propSchema));
            }
        }

        // Add up to 2 optional properties (keeps payload small)
        if (props != null && props.isObject()) {
            int added = 0;
            for (Iterator<Map.Entry<String, JsonNode>> it = props.fields(); it.hasNext() && added < 2;) {
                Map.Entry<String, JsonNode> e = it.next();
                if (obj.has(e.getKey())) continue;
                obj.set(e.getKey(), synthesizeNode(e.getValue()));
                added++;
            }
        }

        return obj;
    }

    /** Core recursive generator for any schema node. */
    private JsonNode synthesizeNode(JsonNode schema) {
        if (schema == null || schema.isMissingNode()) return F.nullNode();

        // enum beats everything
        if (schema.has("enum") && schema.get("enum").isArray() && schema.get("enum").size() > 0) {
            return schema.get("enum").get(0);
        }

        String type = schema.has("type") && schema.get("type").isTextual()
                ? schema.get("type").asText()
                : "object";

        switch (type) {
            case "string": {
                String fmt = schema.has("format") ? schema.get("format").asText("") : "";
                if ("email".equals(fmt)) return F.textNode(faker.internet().emailAddress());
                if ("uuid".equals(fmt)) return F.textNode(java.util.UUID.randomUUID().toString());
                if ("date-time".equals(fmt)) return F.textNode(java.time.OffsetDateTime.now().toString());

                int minLen = schema.has("minLength") ? schema.get("minLength").asInt(1) : 1;
                int maxLen = schema.has("maxLength") ? schema.get("maxLength").asInt(Math.max(8, minLen)) : Math.max(8, minLen);
                int len = Math.min(Math.max(3, minLen), Math.min(24, maxLen));
                return F.textNode(faker.lorem().characters(len));
            }
            case "integer": {
                int minimum = schema.has("minimum") ? schema.get("minimum").asInt() : 1;
                int maximum = schema.has("maximum") ? schema.get("maximum").asInt(minimum + 1000) : minimum + 1000;
                if (maximum <= minimum) maximum = minimum + 1;
                int value = faker.number().numberBetween(minimum, maximum);
                return F.numberNode(value);
            }
            case "number": {
                double value = faker.number().randomDouble(2, 1, 10_000);
                return F.numberNode(value);
            }
            case "boolean":
                return F.booleanNode(faker.bool().bool());
            case "array": {
                JsonNode items = schema.get("items");
                int minItems = schema.has("minItems") ? schema.get("minItems").asInt(1) : 1;
                int count = Math.min(Math.max(1, minItems), 3);
                var arr = F.arrayNode();
                for (int i = 0; i < count; i++) arr.add(synthesizeNode(items));
                return arr;
            }
            case "object":
            default:
                return synthesizeObject(schema);
        }
    }
}
