package com.example.payment.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
public class LoggingAspect {
    @Around("execution(* com.example.payment..*(..)) && !within(com.example.payment.aop..*)")
    public Object logAround(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.currentTimeMillis();
        try {
            Object result = pjp.proceed();
            long took = System.currentTimeMillis() - start;
            log.info("Executed {} in {} ms", pjp.getSignature(), took);
            return result;
        } catch (Throwable t) {
            long took = System.currentTimeMillis() - start;
            log.error("Error in {} after {} ms", pjp.getSignature(), took, t);
            throw t;
        }
    }
}
