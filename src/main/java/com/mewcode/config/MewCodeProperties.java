package com.mewcode.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 对应 {@code application.yml} 里的 {@code mewcode.*}。
 */
@ConfigurationProperties(prefix = "mewcode")
public class MewCodeProperties {

    private final Remote remote = new Remote();

    public Remote getRemote() {
        return remote;
    }

    public static class Remote {
        /** --remote 未写地址时的默认值 */
        private String defaultAddr = ":18888";

        public String getDefaultAddr() {
            return defaultAddr;
        }

        public void setDefaultAddr(String defaultAddr) {
            this.defaultAddr = defaultAddr;
        }
    }
}
