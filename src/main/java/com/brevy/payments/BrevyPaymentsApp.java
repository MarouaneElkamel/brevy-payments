package com.brevy.payments;

import com.brevy.payments.config.ApplicationProperties;
import com.brevy.payments.config.CRLFLogConverter;
import com.brevy.payments.mcp.CustomerMcpTools;
import com.brevy.payments.mcp.DecisionMcpTools;
import com.brevy.payments.mcp.IssueMcpTools;
import com.brevy.payments.mcp.TransactionMcpTools;
import jakarta.annotation.PostConstruct;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Collection;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.liquibase.LiquibaseProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import tech.jhipster.config.DefaultProfileUtil;
import tech.jhipster.config.JHipsterConstants;

@SpringBootApplication
@EnableConfigurationProperties({ LiquibaseProperties.class, ApplicationProperties.class })
public class BrevyPaymentsApp {

    private static final Logger LOG = LoggerFactory.getLogger(BrevyPaymentsApp.class);

    private final Environment env;

    public BrevyPaymentsApp(Environment env) {
        this.env = env;
    }

    /**
     * Initializes brevy-payments.
     * <p>
     * Spring profiles can be configured with a program argument --spring.profiles.active=your-active-profile
     * <p>
     * You can find more information on how profiles work with JHipster on <a href="https://www.jhipster.tech/profiles/">https://www.jhipster.tech/profiles/</a>.
     */
    @PostConstruct
    public void initApplication() {
        Collection<String> activeProfiles = Arrays.asList(env.getActiveProfiles());
        if (
            activeProfiles.contains(JHipsterConstants.SPRING_PROFILE_DEVELOPMENT) &&
            activeProfiles.contains(JHipsterConstants.SPRING_PROFILE_PRODUCTION)
        ) {
            LOG.error(
                "You have misconfigured your application! It should not run " + "with both the 'dev' and 'prod' profiles at the same time."
            );
        }
        if (
            activeProfiles.contains(JHipsterConstants.SPRING_PROFILE_DEVELOPMENT) &&
            activeProfiles.contains(JHipsterConstants.SPRING_PROFILE_CLOUD)
        ) {
            LOG.error(
                "You have misconfigured your application! It should not " + "run with both the 'dev' and 'cloud' profiles at the same time."
            );
        }
    }

    /**
     * Register Customer MCP tools for the MCP server.
     */
    @Bean
    public ToolCallbackProvider customerTools(CustomerMcpTools customerMcpTools) {
        LOG.info("Registering Customer MCP tools");
        return MethodToolCallbackProvider.builder().toolObjects(customerMcpTools).build();
    }

    /**
     * Register Transaction MCP tools for the MCP server.
     */
    @Bean
    public ToolCallbackProvider transactionTools(TransactionMcpTools transactionMcpTools) {
        LOG.info("Registering Transaction MCP tools");
        return MethodToolCallbackProvider.builder().toolObjects(transactionMcpTools).build();
    }

    /**
     * Register Decision MCP tools for the MCP server.
     */
    @Bean
    public ToolCallbackProvider decisionTools(DecisionMcpTools decisionMcpTools) {
        LOG.info("Registering Decision MCP tools");
        return MethodToolCallbackProvider.builder().toolObjects(decisionMcpTools).build();
    }

    /**
     * Register Issue MCP tools for the MCP server.
     */
    @Bean
    public ToolCallbackProvider issueTools(IssueMcpTools issueMcpTools) {
        LOG.info("Registering Issue MCP tools");
        return MethodToolCallbackProvider.builder().toolObjects(issueMcpTools).build();
    }

    /**
     * Main method, used to run the application.
     *
     * @param args the command line arguments.
     */
    public static void main(String[] args) {
        var app = new SpringApplication(BrevyPaymentsApp.class);
        DefaultProfileUtil.addDefaultProfile(app);
        Environment env = app.run(args).getEnvironment();
        logApplicationStartup(env);
    }

    private static void logApplicationStartup(Environment env) {
        String protocol = Optional.ofNullable(env.getProperty("server.ssl.key-store"))
            .map(key -> "https")
            .orElse("http");
        String applicationName = env.getProperty("spring.application.name");
        String serverPort = env.getProperty("server.port");
        String contextPath = Optional.ofNullable(env.getProperty("server.servlet.context-path"))
            .filter(StringUtils::isNotBlank)
            .orElse("/");
        var hostAddress = "localhost";
        try {
            hostAddress = InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            LOG.warn("The host name could not be determined, using `localhost` as fallback");
        }
        LOG.info(
            CRLFLogConverter.CRLF_SAFE_MARKER,
            """

            ----------------------------------------------------------
            \tApplication '{}' is running! Access URLs:
            \tLocal: \t\t{}://localhost:{}{}
            \tExternal: \t{}://{}:{}{}
            \tProfile(s): \t{}
            ----------------------------------------------------------""",
            applicationName,
            protocol,
            serverPort,
            contextPath,
            protocol,
            hostAddress,
            serverPort,
            contextPath,
            env.getActiveProfiles().length == 0 ? env.getDefaultProfiles() : env.getActiveProfiles()
        );
    }
}
