package tn.esprit.autoloc;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.PatternLayout;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.repository.IAgenceRepository;
import tn.esprit.autoloc.service.AopProbeService;
import tn.esprit.autoloc.service.IAgenceService;
import tn.esprit.autoloc.web.dto.AgenceRequestDto;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AopServiceTests {
    private static ConfigurableApplicationContext context;
    private static IAgenceService agenceService;
    private static AopProbeService probe;
    private static Logger logger;
    private static ListAppender<ILoggingEvent> appender;

    @TestConfiguration
    static class ProbeConfiguration {
        @Bean
        AopProbeService aopProbeService() {
            return new AopProbeService();
        }
    }

    @BeforeAll
    static void startApplicationWithRealProxies() {
        context = new SpringApplicationBuilder(AutolocApiApplication.class, ProbeConfiguration.class)
                .web(WebApplicationType.NONE)
                .run("--spring.datasource.url=jdbc:h2:mem:aoptests;MODE=MySQL;DB_CLOSE_DELAY=-1",
                        "--spring.datasource.driver-class-name=org.h2.Driver",
                        "--spring.datasource.username=sa", "--spring.datasource.password=",
                        "--spring.jpa.hibernate.ddl-auto=create-drop",
                        "--spring.jpa.show-sql=false", "--logging.level.org.hibernate.SQL=WARN");
        agenceService = context.getBean(IAgenceService.class);
        probe = context.getBean(AopProbeService.class);
        logger = (Logger) LoggerFactory.getLogger("tn.esprit.autoloc.config");
        appender = new ListAppender<>();
        appender.setContext(logger.getLoggerContext());
        appender.start();
        logger.addAppender(appender);
    }

    @BeforeEach
    void clearLogs() {
        appender.list.clear();
    }

    @AfterAll
    static void closeApplication() {
        if (logger != null) logger.detachAppender(appender);
        if (appender != null) appender.stop();
        if (context != null) context.close();
    }

    @Test
    void serviceReelJournaliseParametresRetourEtFin() throws IOException {
        assertThat(AopUtils.isAopProxy(agenceService)).isTrue();
        var result = agenceService.create(new AgenceRequestDto(
                "Agence med med AOP", "Tunis", "Centre Urbain Nord", "98765432"));
        assertThat(result.idAgence()).isPositive();
        assertThat(result.nom()).isEqualTo("Agence med med AOP");
        assertThat(messages()).anyMatch(m -> m.contains("[AOP BEFORE]")
                && m.contains("Agence med med AOP") && m.contains("98765432"));
        assertThat(messages()).anyMatch(m -> m.contains("[AOP AFTER_RETURNING]")
                && m.contains("AgenceResponseDto"));
        assertThat(messages()).anyMatch(m -> m.contains("[AOP AFTER]"));
        assertThat(messages()).anyMatch(m -> m.contains("[AOP AROUND] fin") && m.contains("dureeMs="));
        assertThat(messages()).noneMatch(m -> m.contains("[AOP AFTER_THROWING]"));
        saveEvidence("01-succes-parametres.log");
    }

    @Test
    void exceptionMetierEstJournaliseeEtPropageeSansRetourNormal() throws IOException {
        assertThatThrownBy(() -> agenceService.findById(Long.MAX_VALUE))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(messages()).anyMatch(m -> m.contains("[AOP AFTER_THROWING]")
                && m.contains("ResourceNotFoundException") && m.contains("findById"));
        assertThat(messages()).anyMatch(m -> m.contains("[AOP AFTER]"));
        assertThat(messages()).anyMatch(m -> m.contains("[AOP AROUND] fin"));
        assertThat(messages()).noneMatch(m -> m.contains("[AOP AFTER_RETURNING]"));
        // La methode privee findEntityById appelee en interne n'est pas interceptee.
        assertThat(messages().stream().filter(m -> m.contains("[AOP BEFORE]"))).hasSize(1);
        saveEvidence("02-exception-metier.log");
    }

    @Test
    void aroundExecuteUneSeuleFoisEtConserveLeMemeObjet() {
        Object expected = new Object();
        int before = probe.invocationCount();
        assertThat(probe.echo(expected)).isSameAs(expected);
        assertThat(probe.invocationCount()).isEqualTo(before + 1);
    }

    @Test
    void operationLenteDeclencheUnWarnAuDelaDe1000ms() throws Exception {
        assertThat(probe.slowOperation()).isEqualTo("operation lente terminee");
        assertThat(appender.list).anyMatch(event -> event.getLevel() == Level.WARN
                && event.getFormattedMessage().contains("[AOP SLOW]")
                && event.getFormattedMessage().contains("seuilMs=1000"));
        saveEvidence("03-performance-lente.log");
    }

    @Test
    void methodeVoidAUnAfterReturningEtUnAfter() {
        probe.operationWithoutResult();
        assertThat(messages()).anyMatch(m -> m.contains("[AOP AFTER_RETURNING]")
                && m.contains("null/void"));
        assertThat(messages()).anyMatch(m -> m.contains("[AOP AFTER]"));
    }

    @Test
    void exceptionControleeResteIdentique() {
        IOException expected = new IOException("Erreur de test AOP");
        assertThatThrownBy(() -> probe.checkedFailure(expected)).isSameAs(expected);
        assertThat(messages()).anyMatch(m -> m.contains("[AOP AFTER_THROWING]")
                && m.contains("IOException"));
        assertThat(messages()).noneMatch(m -> m.contains("[AOP AFTER_RETURNING]"));
    }

    @Test
    void repositoryNestPasDansLePointcutDeService() {
        context.getBean(IAgenceRepository.class).findAll();
        assertThat(messages()).isEmpty();
    }

    private static List<String> messages() {
        return appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }

    private static void saveEvidence(String filename) throws IOException {
        Path directory = Path.of("target", "aop-evidence");
        Files.createDirectories(directory);
        PatternLayout layout = new PatternLayout();
        layout.setContext(logger.getLoggerContext());
        layout.setPattern("%date{yyyy-MM-dd HH:mm:ss.SSS} %-5level %logger{0} - %msg%n");
        layout.start();
        try {
            StringBuilder content = new StringBuilder();
            for (ILoggingEvent event : appender.list) content.append(layout.doLayout(event));
            Files.writeString(directory.resolve(filename), content, StandardCharsets.UTF_8);
        } finally {
            layout.stop();
        }
    }
}
