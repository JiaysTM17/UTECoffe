package com.utecoffe.aspect;

import com.utecoffe.entity.AuditLog;
import com.utecoffe.entity.User;
import com.utecoffe.repository.AuditLogRepository;
import com.utecoffe.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

@Aspect
@Component
@Slf4j
public class AuditLogAspect {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Around("@annotation(auditable)")
    public Object auditOperation(ProceedingJoinPoint joinPoint, Auditable auditable) throws Throwable {
        long startTime = System.currentTimeMillis();
        String methodName = joinPoint.getSignature().toShortString();
        String action = auditable.action();
        String entityName = auditable.entityName();

        HttpServletRequest request = null;
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                request = attributes.getRequest();
            }
        } catch (Exception ignored) {}

        String ipAddress = (request != null) ? getClientIp(request) : "127.0.0.1";
        String userAgent = (request != null) ? request.getHeader("User-Agent") : "Unknown";
        if (userAgent != null && userAgent.length() > 250) {
            userAgent = userAgent.substring(0, 250);
        }

        User currentUser = null;
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                String principalName = auth.getName();
                currentUser = userRepository.findByEmailOrPhoneNumber(principalName, principalName).orElse(null);
            }
        } catch (Exception ignored) {}

        Object result = null;
        boolean success = true;
        String errorMessage = null;

        try {
            result = joinPoint.proceed();
        } catch (Throwable ex) {
            success = false;
            errorMessage = ex.getMessage();
            throw ex;
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            String details = String.format("Method: %s, Success: %s, Duration: %d ms", methodName, success, duration);
            if (!success && errorMessage != null) {
                String safeErr = errorMessage.replaceAll("[\\r\\n]+", " ").trim();
                if (safeErr.length() > 180) safeErr = safeErr.substring(0, 180);
                details += ", Error: " + safeErr;
            }
            if (details.length() > 480) {
                details = details.substring(0, 480);
            }

            try {
                boolean txMarkedRollback = false;
                try {
                    if (org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()) {
                        txMarkedRollback = org.springframework.transaction.interceptor.TransactionAspectSupport
                                .currentTransactionStatus().isRollbackOnly();
                    }
                } catch (Exception ignored) {}

                if (success && !txMarkedRollback) {
                    Long extractedEntityId = extractEntityId(result, joinPoint.getArgs());
                    AuditLog auditLog = AuditLog.builder()
                            .user(currentUser)
                            .action(action)
                            .entityName(entityName)
                            .entityId(extractedEntityId)
                            .ipAddress(ipAddress)
                            .userAgent(userAgent)
                            .details(details)
                            .timestamp(LocalDateTime.now())
                            .build();

                    auditLogRepository.save(auditLog);
                }
                log.info("[AUDIT] Action: {} | Entity: {} | Success: {} | IP: {} | Duration: {}ms", action, entityName, success, ipAddress, duration);
            } catch (Exception logEx) {
                log.warn("[AUDIT FAILED] Could not record audit log: {}", logEx.getMessage());
            }
        }

        return result;
    }

    private String getClientIp(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isEmpty()) {
            String first = xf.split(",")[0].trim();
            if (!first.isEmpty() && first.length() <= 45 && first.matches("[0-9a-fA-F:.]+")) {
                return first;
            }
        }
        String remote = request.getRemoteAddr();
        if (remote == null || remote.isBlank()) return "127.0.0.1";
        return remote.length() > 45 ? remote.substring(0, 45) : remote;
    }

    private Long extractEntityId(Object result, Object[] args) {
        try {
            if (result != null) {
                var m = result.getClass().getMethod("getId");
                Object idVal = m.invoke(result);
                if (idVal instanceof Number num) {
                    return num.longValue();
                }
            }
        } catch (Exception ignored) {}
        if (args != null) {
            for (Object arg : args) {
                if (arg instanceof Long l && l > 0) {
                    return l;
                }
            }
        }
        return null;
    }
}
