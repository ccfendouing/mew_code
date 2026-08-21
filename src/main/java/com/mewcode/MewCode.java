// 来源：公众号@小林coding
// 后端八股网站：xiaolincoding.com
// Agent网站：xiaolinnote.com
// 简历模版：jianli.xiaolinnote.com


package com.mewcode;

import com.mewcode.config.AppConfig;
import com.mewcode.config.ConfigLoader;
import com.mewcode.config.McpServerConfig;
import com.mewcode.mode.CliArgs;
import com.mewcode.mode.TeammateMode;
import com.mewcode.teams.TeamManager;
import com.mewcode.tool.ToolRegistry;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

/**
 * 单一 Spring Boot 应用入口。三种模式（print / remote / tui）由 {@link com.mewcode.mode.ModeDispatcher} 按参数分发；
 * {@code --teammate} 为子进程旁路，不启动容器。
 */
@SpringBootApplication
public class MewCode {

    private static CliArgs cliArgs;

    public static void main(String[] args) {
        // 格式：mewcode --teammate --team-name <t> --agent-name <n>（见 SpawnDispatcher.buildTeammateCLI）
        if (args.length > 0 && args[0].equals("--teammate")) {
            TeammateMode.run(args);
            return;
        }

        cliArgs = CliArgs.parse(args);

        SpringApplication app = new SpringApplication(MewCode.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.setBannerMode(Banner.Mode.OFF);
        app.run(args);
    }

    @Bean
    static CliArgs cliArgs() {
        return cliArgs;
    }

    @Bean
    static AppConfig appConfig(CliArgs cli) {
        try {
            return ConfigLoader.load(cli.configPath());
        } catch (ConfigLoader.ConfigException e) {
            System.err.println("Configuration error: " + e.getMessage());
            System.exit(1);
            throw new IllegalStateException(e);
        }
    }

    /** 测试兼容入口，委托 {@link TeammateMode#buildRegistry}。 */
    static ToolRegistry buildTeammateRegistry(
            String workDir,
            String protocol,
            String sessionId,
            TeamManager teamMgr,
            String teamName,
            String memberName,
            List<McpServerConfig> mcpConfigs) {
        return TeammateMode.buildRegistry(
                workDir, protocol, sessionId, teamMgr, teamName, memberName, mcpConfigs);
    }
}
