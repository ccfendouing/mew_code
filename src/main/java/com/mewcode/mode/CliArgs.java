package com.mewcode.mode;

/**
 * CLI 参数：区分 print / remote / tui 三种模式（teammate 不经此解析）。
 * <p>
 * {@code --remote} 未带地址时 {@link #remoteAddr()} 为 {@code null}，
 * 由运行时使用 {@code application.yml} 中 {@code mewcode.remote.default-addr}。
 */
public final class CliArgs {

    private final String configPath;
    private final boolean remoteMode;
    /** 仅当 {@code --remote=addr} 时有值；裸 {@code --remote} 为 null */
    private final String remoteAddr;
    private final String printPrompt;
    private final String outputFormat;

    private CliArgs(
            String configPath,
            boolean remoteMode,
            String remoteAddr,
            String printPrompt,
            String outputFormat) {
        this.configPath = configPath;
        this.remoteMode = remoteMode;
        this.remoteAddr = remoteAddr;
        this.printPrompt = printPrompt;
        this.outputFormat = outputFormat;
    }

    public static CliArgs parse(String[] args) {
        String configPath = null;
        boolean remoteMode = false;
        String remoteAddr = null;
        String printPrompt = null;
        String outputFormat = "text";

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("-p") && i + 1 < args.length) {
                printPrompt = args[++i];
            } else if (arg.startsWith("-p=")) {
                printPrompt = arg.substring("-p=".length());
            } else if (arg.equals("--output-format") && i + 1 < args.length) {
                outputFormat = args[++i];
            } else if (arg.startsWith("--output-format=")) {
                outputFormat = arg.substring("--output-format=".length());
            } else if (arg.equals("--remote")) {
                remoteMode = true;
            } else if (arg.startsWith("--remote=")) {
                remoteMode = true;
                remoteAddr = arg.substring("--remote=".length());
            } else if (configPath == null) {
                configPath = arg;
            }
        }

        if (configPath == null) {
            String envPath = System.getenv("MEWCODE_CONFIG");
            if (envPath != null && !envPath.isBlank()) {
                configPath = envPath;
            }
        }

        return new CliArgs(configPath, remoteMode, remoteAddr, printPrompt, outputFormat);
    }

    public String configPath() {
        return configPath;
    }

    public boolean remoteMode() {
        return remoteMode;
    }

    /** 显式 {@code --remote=addr}；裸 {@code --remote} 返回 null。 */
    public String remoteAddr() {
        return remoteAddr;
    }

    public String printPrompt() {
        return printPrompt;
    }

    public String outputFormat() {
        return outputFormat;
    }

    public boolean printMode() {
        return printPrompt != null;
    }
}
