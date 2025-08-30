package com.example.cli;

import com.example.core.ContractParser;
import com.example.core.Runner;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.nio.file.Path;

@Command(name = "ai-tester", mixinStandardHelpOptions = true, version = "0.1",
        description = "Postman-like CLI AI tester")
public class CliMain implements Runnable {

    @Parameters(index = "0", description = "The contract file (JSON)")
    private String contractPath;

    @Option(names = "--no-fail", description = "Do not exit with error code even if tests fail (useful for local runs)")
    private boolean noFail;

    @Override
    public void run() {
        var parser = new ContractParser();
        var contract = parser.parse(Path.of(contractPath));
        boolean ok = new Runner().run(contract);

        if (noFail) {
            System.out.println(ok ? "[done] All cases passed" : "[done] Some cases failed (ignored in --no-fail mode)");
        } else {
            System.exit(ok ? 0 : 1); // strict mode (default for CI)
        }
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new CliMain()).execute(args);
        System.exit(exitCode);
    }
}
