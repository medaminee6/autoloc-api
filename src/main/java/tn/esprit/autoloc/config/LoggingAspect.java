package tn.esprit.autoloc.config;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collection;

@Aspect
@Component
@Slf4j
@Order(10)
public class LoggingAspect {

    @Before("tn.esprit.autoloc.config.ServicePointcuts.serviceMethods()")
    public void logMethodEntry(JoinPoint joinPoint) {
        log.info("[AOP BEFORE] methode={} parametres={}",
                joinPoint.getSignature().toShortString(), Arrays.deepToString(joinPoint.getArgs()));
    }

    @AfterReturning(pointcut = "tn.esprit.autoloc.config.ServicePointcuts.serviceMethods()",
            returning = "result")
    public void logMethodSuccess(JoinPoint joinPoint, Object result) {
        String description;
        if (result instanceof Collection<?> collection) {
            description = "Collection taille=" + collection.size();
        } else {
            description = result == null ? "null/void" : result.getClass().getSimpleName();
        }
        log.info("[AOP AFTER_RETURNING] methode={} resultat={}",
                joinPoint.getSignature().toShortString(), description);
    }

    @After("tn.esprit.autoloc.config.ServicePointcuts.serviceMethods()")
    public void logMethodExit(JoinPoint joinPoint) {
        // Comme finally : ce message apparait aussi si une exception est levee.
        log.info("[AOP AFTER] methode={} execution terminee",
                joinPoint.getSignature().toShortString());
    }
}
