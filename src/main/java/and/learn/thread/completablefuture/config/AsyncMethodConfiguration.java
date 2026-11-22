package and.learn.thread.completablefuture.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/* Classe usata per rendere i metodi asincroni tramite l'uso dell'annotation:
* org.springframework.scheduling.annotation.Async;*/
@EnableAsync
@Configuration
public class AsyncMethodConfiguration {

    /**L'Executor che viene qui creato e restituito,
     * viene utilizzato dalla classe AsyncMethodService*/
    @Bean("executorAsync")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("PrefixThread-");
        executor.initialize();
        return executor;
    }
}
