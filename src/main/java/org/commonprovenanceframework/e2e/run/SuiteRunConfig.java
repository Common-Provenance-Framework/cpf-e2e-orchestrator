package org.commonprovenanceframework.e2e.run;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
@EnableScheduling
public class SuiteRunConfig {

    @Bean(destroyMethod = "shutdownNow")
    public ExecutorService suiteRunExecutor() {
        return Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "suite-run");
            thread.setDaemon(true);
            return thread;
        });
    }
}
