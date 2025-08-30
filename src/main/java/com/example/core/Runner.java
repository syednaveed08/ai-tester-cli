package com.example.core;

import com.example.core.model.Contract;
import com.example.core.model.TestCaseKind;
import com.example.core.model.TestResult;
import com.networknt.schema.ValidationMessage;
import okhttp3.*;
import java.util.*;
import java.nio.file.Path;

/**
 * Executes a single contract across HAPPY + (optional) negative cases,
 * validates status & schema, and writes a JUnit XML report.
 */
public class Runner {

    private final OkHttpClient client = new OkHttpClient();

    private final BodySynthesizer synthesizer = new BodySynthesizer();
    private final NegativeBodyMutator negMutator = new NegativeBodyMutator();
    private final JUnitXmlReporter reporter = new JUnitXmlReporter();

    /** Run all cases for the given contract; returns true if all passed. */
    public boolean run(Contract c) {
        try {
            final String url = normalize(c.baseUrl()) + c.endpoint();

            // Determine which cases to run
            final boolean hasBodySchema = c.request() != null && c.request().schema() != null;
            final boolean sendBody = needsBody(c);
            final List<TestCaseKind> kinds = new ArrayList<>();
            kinds.add(TestCaseKind.HAPPY);
            if (sendBody && hasBodySchema) {
                kinds.add(TestCaseKind.MISSING_REQUIRED);
                kinds.add(TestCaseKind.WRONG_TYPE);
                kinds.add(TestCaseKind.BOUNDARY_TOO_SHORT);
                kinds.add(TestCaseKind.EMPTY_ARRAY);
            }

            final List<TestResult> results = new ArrayList<>();

            for (TestCaseKind kind : kinds) {
                long t0 = System.currentTimeMillis();

                // Build request body (if needed)
                String bodyJson = null;
                if (sendBody) {
                    String valid = hasBodySchema ? synthesizer.synthesize(c.request().schema()) : "{}";
                    bodyJson = (kind == TestCaseKind.HAPPY)
                            ? valid
                            : negMutator.mutate(c.request().schema(), kind, valid);
                    // If we cannot construct a negative variant, skip it
                    if (bodyJson == null && kind != TestCaseKind.HAPPY) continue;
                }

                RequestBody body = sendBody
                        ? RequestBody.create(bodyJson, MediaType.parse("application/json; charset=utf-8"))
                        : null;

                Request.Builder rb = new Request.Builder().url(url).method(c.method(), body);

                // headers
                if (c.request() != null && c.request().headers() != null) {
                    for (Map.Entry<String, String> h : c.request().headers().entrySet()) {
                        rb.addHeader(h.getKey(), h.getValue());
                    }
                }

                // bearer auth via env var
                if (c.auth() != null && "bearer".equalsIgnoreCase(c.auth().type())) {
                    String token = System.getenv(c.auth().envVar());
                    if (token != null && !token.isBlank()) {
                        rb.addHeader("Authorization", "Bearer " + token);
                    } else {
                        System.out.println("[warn] Missing env var for bearer token: " + c.auth().envVar());
                    }
                }

                boolean passed;
                String details = "";

                try (Response resp = client.newCall(rb.build()).execute()) {
                    int code = resp.code();
                    String respBody = resp.body() != null ? resp.body().string() : "";

                    int expected = expectedStatus(c, kind);
                    boolean statusOk = (code == expected);

                    // Only validate schema on HAPPY path
                    Set<ValidationMessage> schemaViolations = Collections.emptySet();
                    if (kind == TestCaseKind.HAPPY && c.response() != null && c.response().schema() != null) {
                        schemaViolations = JsonSchemaValidator.validate(respBody, c.response().schema());
                    }

                    passed = statusOk && schemaViolations.isEmpty();

                    if (!statusOk) {
                        details += "Expected status " + expected + " but got " + code + "\n";
                    }
                    if (!schemaViolations.isEmpty()) {
                        details += "Schema violations:\n";
                        for (ValidationMessage v : schemaViolations) {
                            details += " - " + v.getMessage() + "\n";
                        }
                    }

                    System.out.println((passed ? "[pass] " : "[fail] ")
                            + c.name() + " :: " + kind.name());
                } catch (Exception e) {
                    passed = false;
                    details = "Exception: " + e.getClass().getSimpleName() + ": " + e.getMessage();
                    System.err.println("[fail] " + c.name() + " :: " + kind.name() + " :: " + details);
                }

                long dt = System.currentTimeMillis() - t0;
                results.add(new TestResult(c.name(), kind, passed, details, dt));
            }

            // Write JUnit XML (CI-readable)
            reporter.write(c.name(), results, Path.of("build", "test-results", "ai-tester"));

            // Suite is pass iff ALL cases passed
            return results.stream().allMatch(TestResult::passed);

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Decide if this HTTP method should include a body for this contract. */
    private boolean needsBody(Contract c) {
        if (c == null || c.method() == null) return false;
        String m = c.method().toUpperCase(Locale.ROOT);
        return switch (m) {
            case "POST", "PUT", "PATCH" -> true;
            case "DELETE" -> c.request() != null && c.request().schema() != null; // allow body if schema provided
            default -> false; // GET/HEAD/OPTIONS...
        };
    }

    /** Expected status per case (defaults: 200 for HAPPY, 400 for negatives). */
    private int expectedStatus(Contract c, TestCaseKind kind) {
        if (c.response() == null) return (kind == TestCaseKind.HAPPY ? 200 : 400);
        Integer ok = c.response().status();
        Integer neg = c.response().negativeStatus(); // may be null
        if (kind == TestCaseKind.HAPPY) return ok != null ? ok : 200;
        return neg != null ? neg : 400;
    }

    /** Build request body JSON using the schema (handled by BodySynthesizer). */
    private RequestBody buildBody(Contract c) {
        String jsonString = "{}";
        if (c.request() != null && c.request().schema() != null) {
            jsonString = synthesizer.synthesize(c.request().schema());
        }
        MediaType json = MediaType.parse("application/json; charset=utf-8");
        // OkHttp 4.12.0 signature: (String content, MediaType mediaType)
        return RequestBody.create(jsonString, json);
    }

    private String normalize(String base) {
        if (base == null || base.isBlank()) return "";
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }
}
