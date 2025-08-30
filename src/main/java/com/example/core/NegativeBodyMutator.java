package com.example.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.*;
import com.example.core.model.TestCaseKind;

import java.util.Iterator;
import java.util.Map;

public class NegativeBodyMutator {
    private static final ObjectMapper M = new ObjectMapper();

    /** Return a mutated JSON string for the given case. If cannot mutate, returns null (skip). */
    public String mutate(JsonNode requestSchema, TestCaseKind kind, String validJson) {
        if (requestSchema == null || validJson == null) return null;
        try {
            JsonNode node = M.readTree(validJson);
            if (!(node instanceof ObjectNode obj)) return null;

            switch (kind) {
                case MISSING_REQUIRED -> {
                    var req = requestSchema.get("required");
                    var props = requestSchema.get("properties");
                    if (req != null && req.isArray() && req.size() > 0 && props != null && props.isObject()) {
                        String field = req.get(0).asText();
                        obj.remove(field);
                        return obj.toString();
                    }
                    return null; // nothing to remove
                }
                case WRONG_TYPE -> {
                    var props = requestSchema.get("properties");
                    if (props != null && props.isObject()) {
                        for (Iterator<Map.Entry<String, JsonNode>> it = props.fields(); it.hasNext();) {
                            var e = it.next();
                            String k = e.getKey();
                            if (!obj.has(k)) continue;
                            String t = e.getValue().has("type") && e.getValue().get("type").isTextual()
                                    ? e.getValue().get("type").asText() : "string";
                            // swap to a different type
                            switch (t) {
                                case "string" -> obj.set(k, M.getNodeFactory().numberNode(123));
                                case "integer", "number" -> obj.set(k, M.getNodeFactory().textNode("not-a-number"));
                                case "boolean" -> obj.set(k, M.getNodeFactory().textNode("true"));
                                case "array" -> obj.set(k, M.getNodeFactory().textNode("not-an-array"));
                                case "object" -> obj.set(k, M.getNodeFactory().textNode("not-an-object"));
                                default -> obj.set(k, M.getNodeFactory().textNode("wrong"));
                            }
                            return obj.toString();
                        }
                    }
                    return null;
                }
                case BOUNDARY_TOO_SHORT -> {
                    var props = requestSchema.get("properties");
                    if (props != null && props.isObject()) {
                        for (Iterator<Map.Entry<String, JsonNode>> it = props.fields(); it.hasNext();) {
                            var e = it.next();
                            String k = e.getKey();
                            var ps = e.getValue();
                            if (ps.has("type") && "string".equals(ps.get("type").asText()) && ps.has("minLength")) {
                                int min = ps.get("minLength").asInt(1);
                                int shorter = Math.max(0, min - 1);
                                ((ObjectNode) obj).set(k, TextNode.valueOf("x".repeat(shorter)));
                                return obj.toString();
                            }
                        }
                    }
                    return null;
                }
                case EMPTY_ARRAY -> {
                    var props = requestSchema.get("properties");
                    if (props != null && props.isObject()) {
                        for (Iterator<Map.Entry<String, JsonNode>> it = props.fields(); it.hasNext();) {
                            var e = it.next();
                            String k = e.getKey();
                            var ps = e.getValue();
                            if (ps.has("type") && "array".equals(ps.get("type").asText())) {
                                ((ObjectNode) obj).set(k, M.getNodeFactory().arrayNode()); // empty []
                                return obj.toString();
                            }
                        }
                    }
                    return null;
                }
                default -> { return null; }
            }
        } catch (Exception ignored) {}
        return null;
    }
}
