// 来源：公众号@小林coding
// 后端八股网站：xiaolincoding.com
// Agent网站：xiaolinnote.com
// 简历模版：jianli.xiaolinnote.com


package com.mewcode;

import com.mewcode.config.AppConfig;
import com.mewcode.config.ConfigLoader;
import com.mewcode.config.McpServerConfig;
import com.mewcode.config.MewCodeProperties;
import com.mewcode.mode.CliArgs;
import com.mewcode.mode.TeammateMode;
import com.mewcode.remote.RemoteServer;
import com.mewcode.teams.TeamManager;
import com.mewcode.tool.ToolRegistry;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 启动入口。
 * <ul>
 *   <li>{@code application.yml} → {@link MewCodeProperties}</li>
 *   <li>{@code .mewcode/config.yaml} → {@link AppConfig}（ConfigLoader）</li>
 *   <li>命令行 → {@link CliArgs}</li>
 *   <li>{@code --remote} 启内嵌 Tomcat；其它模式 {@code WebApplicationType.NONE}</li>
 * </ul>
 */
@SpringBootApplication
@EnableConfigurationProperties(MewCodeProperties.class)
public class MewCode {

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--teammate")) {
            TeammateMode.run(args);
            return;
        }

        CliArgs cli = CliArgs.parse(args);
        SpringApplication app = new SpringApplication(MewCode.class);
        if (cli.remoteMode()) {
            String addr = cli.remoteAddr() != null ? cli.remoteAddr() : ":18888";
            Map<String, Object> props = new HashMap<>();
            props.put("server.port", RemoteServer.parsePort(addr));
            props.put("server.address", "0.0.0.0");
            app.setDefaultProperties(props);
        } else {
            app.setWebApplicationType(WebApplicationType.NONE);
        }
        app.run(args);
    }

    @Bean
    CliArgs cliArgs(ApplicationArguments args) {
        return CliArgs.parse(args.getSourceArgs());
    }

    @Bean
    AppConfig appConfig(CliArgs cli) {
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
