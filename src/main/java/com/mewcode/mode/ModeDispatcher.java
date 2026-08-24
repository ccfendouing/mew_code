package com.mewcode.mode;

import com.mewcode.print.PrintMode;
import com.mewcode.tui.MewCodeModel;
import com.mewcode.tui.tea.Program;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import sun.misc.Signal;

/**
 * 按 CLI 分发 print / remote / tui。
 * remote 由 Spring Web 接管，此处直接返回，进程由内嵌 Tomcat 保活。
 */
@Component
public class ModeDispatcher implements ApplicationRunner {

    private final CliArgs cli;
    private final ObjectProvider<PrintMode> printMode;
    private final ObjectProvider<MewCodeModel> tuiModel;

    public ModeDispatcher(
            CliArgs cli,
            ObjectProvider<PrintMode> printMode,
            ObjectProvider<MewCodeModel> tuiModel) {
        this.cli = cli;
        this.printMode = printMode;
        this.tuiModel = tuiModel;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (cli.printMode()) {
            PrintMode.OutputFormat fmt = "stream-json".equals(cli.outputFormat())
                    ? PrintMode.OutputFormat.STREAM_JSON
                    : PrintMode.OutputFormat.TEXT;
            printMode.getObject().run(cli.printPrompt(), fmt);
            return;
        }
        if (cli.remoteMode()) {
            // Tomcat 提供 static/index.html 与 /ws，RemoteServer 已在启动时初始化
            return;
        }
        runTui();
    }

    private void runTui() {
        var model = tuiModel.getObject();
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
