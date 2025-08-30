package com.example.core;

import com.example.core.model.TestResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class JUnitXmlReporter {

    public void write(String suiteName, List<TestResult> results, Path outDir) {
        try {
            Files.createDirectories(outDir);
            String fileSafe = suiteName.replaceAll("[^A-Za-z0-9._-]", "_");
            Path out = outDir.resolve("TEST-" + fileSafe + ".xml");

            int tests = results.size();
            int failures = (int) results.stream().filter(r -> !r.passed()).count();

            var sb = new StringBuilder();
            sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            sb.append("<testsuite name=\"").append(escape(suiteName)).append("\" tests=\"")
                    .append(tests).append("\" failures=\"").append(failures).append("\">\n");

            for (var r : results) {
                sb.append("  <testcase classname=\"").append(escape(suiteName))
                        .append("\" name=\"").append(escape(r.kind().name())).append("\" time=\"")
                        .append(r.millis() / 1000.0).append("\">");
                if (!r.passed()) {
                    sb.append("<failure message=\"").append(escape(shorten(r.details(), 400))).append("\">")
                            .append("<![CDATA[").append(r.details() == null ? "" : r.details()).append("]]>")
                            .append("</failure>");
                }
                sb.append("</testcase>\n");
            }
            sb.append("</testsuite>\n");

            Files.writeString(out, sb.toString());
            System.out.println("[report] JUnit XML -> " + out);
        } catch (IOException e) {
            System.err.println("[report] Failed to write JUnit XML: " + e.getMessage());
        }
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
                .replace("\"","&quot;").replace("'","&apos;");
    }
    private static String shorten(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
