package tn.esprit.autoloc.config;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
@Order(20)
public class ExceptionHandlingAspect {

    @AfterThrowing(pointcut = "tn.esprit.autoloc.config.ServicePointcuts.serviceMethods()",
            throwing = "exception")
    public void logMethodException(JoinPoint joinPoint, Throwable exception) {
        log.error("[AOP AFTER_THROWING] methode={} exception={} message={}",
                joinPoint.getSignature().toShortString(),
                exception.getClass().getSimpleName(), exception.getMessage());
        // L'exception continue vers l'appelant et le GlobalExceptionHandler existant.
    }
}
