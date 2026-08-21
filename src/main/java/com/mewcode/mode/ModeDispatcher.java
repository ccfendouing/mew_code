package com.mewcode.mode;

import com.mewcode.config.AppConfig;
import com.mewcode.print.PrintMode;
import com.mewcode.remote.RemoteServer;
import com.mewcode.tui.MewCodeModel;
import com.mewcode.tui.tea.Program;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import sun.misc.Signal;

import java.util.List;

/**
 * 单一 Spring Boot 应用内按 CLI 参数分发三种模式：print / remote / tui。
 */
@Component
public class ModeDispatcher implements ApplicationRunner {

    private final AppConfig config;
    private final CliArgs cli;

    public ModeDispatcher(AppConfig config, CliArgs cli) {
        this.config = config;
        this.cli = cli;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (cli.printMode()) {
            runPrint();
            return;
        }
        if (cli.remoteMode()) {
            runRemote();
            return;
        }
        runTui();
    }

    private void runPrint() {
        PrintMode.OutputFormat fmt = "stream-json".equals(cli.outputFormat())
                ? PrintMode.OutputFormat.STREAM_JSON
                : PrintMode.OutputFormat.TEXT;
        PrintMode.run(config, cli.printPrompt(), fmt);
    }

    private void runRemote() {
        var server = new RemoteServer(
                config.getProviders(),
                config.getMcpServers() != null ? config.getMcpServers() : List.of(),
                config.getHooks() != null ? config.getHooks() : List.of(),
                cli.remoteAddr(),
                config.isEnableCoordinatorMode(),
                !config.isForkEnabled()
        );
        try {
            server.run();
        } catch (Exception e) {
            System.err.println("Remote server error: " + e.getMessage());
            System.exit(1);
        }
    }

    private void runTui() {
        var model = new MewCodeModel(
                config.getProviders(),
                config.getMcpServers() != null ? config.getMcpServers() : List.of(),
                config.getHooks() != null ? config.getHooks() : List.of(),
                config.isEnableCoordinatorMode(),
                !config.isForkEnabled()
        );

        var program = new Program(model);
        model.setProgram(program);

        System.out.print("\033[?25l");

        Thread.ofVirtual().start(() -> {
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            try {
                Signal.handle(new Signal("INT"), sig -> model.handleSigint());
            } catch (IllegalArgumentException ignored) {}
        });

        try {
            program.run();
        } finally {
            System.out.print("\033[?25h");
            System.out.flush();
        }
    }
}
