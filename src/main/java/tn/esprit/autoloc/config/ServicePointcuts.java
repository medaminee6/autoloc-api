package tn.esprit.autoloc.config;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class ServicePointcuts {

    // Services AutoLoc uniquement, y compris leurs futurs sous-packages.
    @Pointcut("execution(public * tn.esprit.autoloc.service..*.*(..))")
    public void serviceMethods() {
    }
}
