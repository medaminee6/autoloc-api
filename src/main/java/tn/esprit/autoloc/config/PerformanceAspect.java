package tn.esprit.autoloc.config;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Aspect
@Component
@Slf4j
@Order(0)
public class PerformanceAspect {

    private static final long SLOW_METHOD_NANOS = TimeUnit.MILLISECONDS.toNanos(1000);

    @Around("tn.esprit.autoloc.config.ServicePointcuts.serviceMethods()")
    public Object measureExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.nanoTime();
        String method = joinPoint.getSignature().toShortString();
        log.info("[AOP AROUND] debut methode={}", method);
        try {
            // Exactement un appel ; resultat et exception restent inchanges.
            return joinPoint.proceed();
        } finally {
            long elapsed = System.nanoTime() - start;
            String duration = String.format(Locale.ROOT, "%.3f", elapsed / 1_000_000.0);
            log.info("[AOP AROUND] fin methode={} dureeMs={}", method, duration);
            if (elapsed > SLOW_METHOD_NANOS) {
                log.warn("[AOP SLOW] methode={} dureeMs={} seuilMs=1000", method, duration);
            }
        }
    }
}
