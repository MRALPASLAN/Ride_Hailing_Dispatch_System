import benchmark.BenchmarkRunner;
import cli.CommandProcessor;
import core.DispatchSystem;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equalsIgnoreCase("--benchmark")) {
            BenchmarkRunner.runAll();
            return;
        }

        DispatchSystem system = new DispatchSystem();
        CommandProcessor cli = new CommandProcessor(system);

        if (args.length > 0) {
            runScriptFile(args[0], cli);
            return;
        }

        runInteractiveCli(cli);
    }

    private static void runScriptFile(String filePath, CommandProcessor cli) {
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                System.out.println("> " + line);
                boolean keepRunning = cli.execute(line);
                System.out.println();
                if (!keepRunning) {
                    break;
                }
            }
        } catch (IOException e) {
            System.out.println("ERROR: " + e.getMessage());
        }
    }

    private static void runInteractiveCli(CommandProcessor cli) throws IOException {
        System.out.println("Mini Ride-Hailing Dispatch CLI (type 'help' or 'exit')");
        System.out.println();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))) {
            while (true) {
                System.out.print("dispatch> ");
                String line = reader.readLine();
                if (line == null) {
                    break;
                }
                boolean keepRunning = cli.execute(line);
                if (!line.trim().isEmpty()) {
                    System.out.println();
                }
                if (!keepRunning) {
                    break;
                }
            }
        }
    }
}
