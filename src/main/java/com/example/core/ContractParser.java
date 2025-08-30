package com.example.core;

import com.example.core.model.Contract;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;

public class ContractParser {
    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public Contract parse(Path path) {
        try {
            var json = Files.readString(path);
            return mapper.readValue(json, Contract.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse contract at " + path, e);
        }
    }
}
