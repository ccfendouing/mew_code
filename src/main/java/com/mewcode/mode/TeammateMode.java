package com.mewcode.mode;

import com.mewcode.config.AppConfig;
import com.mewcode.config.ConfigLoader;
import com.mewcode.config.McpServerConfig;
import com.mewcode.config.ProviderConfig;
import com.mewcode.llm.LlmClient;
import com.mewcode.prompt.PromptBuilder;
import com.mewcode.teams.TeamManager;
import com.mewcode.teams.TeamTools;
import com.mewcode.teams.TeammateRunner;
import com.mewcode.tool.ToolRegistry;
import com.mewcode.tool.impl.BashTool;
import com.mewcode.tool.impl.EditFileTool;
import com.mewcode.tool.impl.GlobTool;
import com.mewcode.tool.impl.GrepTool;
import com.mewcode.tool.impl.ReadFileTool;
import com.mewcode.tool.impl.WriteFileTool;
import sun.misc.Signal;

import java.util.List;

/**
 * 队友子进程入口：不启动 Spring，由 Lead spawn 拉起。
 */
public final class TeammateMode {

    private TeammateMode() {}

    /**
     * 队友工作进程入口：加载配置、建 LLM 客户端和工具白名单，接入 lead 建好的团队，
     * 然后进入 TeammateRunner 的常驻循环。
     */
    public static void run(String[] args) {
        String teamName = null;
        String memberName = null;
        for (int i = 1; i < args.length; i++) {
            if (args[i].equals("--team-name") && i + 1 < args.length) {
                teamName = args[++i];
            } else if (args[i].equals("--agent-name") && i + 1 < args.length) {
                memberName = args[++i];
            }
        }
        if (teamName == null || teamName.isEmpty() || memberName == null || memberName.isEmpty()) {
            System.err.println("--teammate requires --team-name and --agent-name");
            System.exit(1);
            return;
        }

        AppConfig config;
        try {
            config = ConfigLoader.load(System.getenv("MEWCODE_CONFIG"));
        } catch (ConfigLoader.ConfigException e) {
            System.err.println("Configuration error: " + e.getMessage());
            System.exit(1);
            return;
        }
        if (config.getProviders() == null || config.getProviders().isEmpty()) {
            System.err.println("no providers configured");
            System.exit(1);
            return;
        }
        ProviderConfig provider = config.getProviders().get(0);

        String workDir = System.getProperty("user.dir");
        String sessionId = java.util.UUID.randomUUID().toString();

        var skillCatalog = com.mewcode.skill.SkillCatalog.loadCatalog(workDir);

        var env = PromptBuilder.detectEnvironment(provider.getModel());
        var options = new PromptBuilder.BuildOptions(skillCatalog.buildSection(workDir));
        String systemPrompt = PromptBuilder.buildSystemPrompt(env, options);
        LlmClient client = LlmClient.create(provider, systemPrompt);
        String protocol = provider.getProtocol();

        TeamManager teamMgr = new TeamManager();
        TeamManager.Team team = teamMgr.getTeam(teamName);
        if (team == null) {
            team = new TeamManager.Team(teamName, TeamManager.TeamMode.IN_PROCESS);
            teamMgr.createTeamWith(team);
        }

        ToolRegistry registry = buildRegistry(
                workDir, protocol, sessionId, teamMgr, teamName, memberName, config.getMcpServers());

        TeamManager.Member member = team.addMember(memberName, client, registry, protocol, provider);

        var loadSkillTool = new com.mewcode.tool.impl.LoadSkillTool();
        loadSkillTool.setCatalog(skillCatalog);
        loadSkillTool.setOnActivate((name, body) ->
                member.conv.addSystemReminder("<skill-name>" + name + "</skill-name>\n" + body));
        registry.register(loadSkillTool);

        var installSkillTool = new com.mewcode.tool.impl.InstallSkillTool();
        installSkillTool.setCatalog(skillCatalog);
        registry.register(installSkillTool);

        Thread mainThread = Thread.currentThread();
        try {
            Signal.handle(new Signal("INT"), sig -> mainThread.interrupt());
        } catch (IllegalArgumentException ignored) {}
        try {
            Signal.handle(new Signal("TERM"), sig -> mainThread.interrupt());
        } catch (IllegalArgumentException ignored) {}

        String addendum = TeammateRunner.buildTeammateAddendum(teamName, memberName, null);

        System.err.printf("[teammate %s/%s] booted, awaiting tasks%n", teamName, memberName);
        TeammateRunner.runInProcessTeammate(team, member, "", addendum);
    }

    /**
     * 组装队友工具集：文件与命令工具、工具检索、Worktree 切换、MCP 扩展，再加上
     * 团队协作工具（按自己的名字发消息，以及读写团队共享任务板）。
     */
    public static ToolRegistry buildRegistry(
            String workDir,
            String protocol,
            String sessionId,
            TeamManager teamMgr,
            String teamName,
            String memberName,
            List<McpServerConfig> mcpConfigs) {
        ToolRegistry registry = new ToolRegistry();
        registry.register(new ReadFileTool());
        registry.register(new WriteFileTool());
        registry.register(new EditFileTool());
        registry.register(new BashTool());
        registry.register(new GlobTool());
        registry.register(new GrepTool());

        registry.register(new com.mewcode.tool.impl.ToolSearchTool(registry, protocol));
        registry.register(new com.mewcode.tool.SyntheticOutputTool());

        var worktreeManager = new com.mewcode.worktree.WorktreeManager(workDir, List.of(), 720);
        registry.register(new com.mewcode.tool.impl.EnterWorktreeTool(worktreeManager, sessionId));
        registry.register(new com.mewcode.tool.impl.ExitWorktreeTool(worktreeManager));

        registry.register(new TeamTools.SendMessageTool(teamMgr, memberName));
        registry.register(new com.mewcode.teams.TeamTaskTools.TaskCreateTool(teamMgr, teamName, memberName));
        registry.register(new com.mewcode.teams.TeamTaskTools.TaskGetTool(teamMgr, teamName));
        registry.register(new com.mewcode.teams.TeamTaskTools.TaskListTool(teamMgr, teamName));
        registry.register(new com.mewcode.teams.TeamTaskTools.TaskUpdateTool(teamMgr, teamName));

        if (mcpConfigs != null && !mcpConfigs.isEmpty()) {
            try {
                var result = new com.mewcode.mcp.McpManager(mcpConfigs).connectAll();
                for (var t : result.tools()) registry.register(t);
                for (var e : result.errors()) System.err.println("MCP error: " + e);
            } catch (Exception e) {
                System.err.println("MCP setup failed: " + e.getMessage());
            }
        }

        return registry;
    }
}
