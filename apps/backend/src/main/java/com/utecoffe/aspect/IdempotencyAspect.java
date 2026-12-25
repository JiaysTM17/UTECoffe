package com.utecoffe.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.utecoffe.dto.response.ApiResponse;
import com.utecoffe.service.IdempotencyService;
import com.utecoffe.service.IdempotencyService.IdempotencyCheckResult;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindingResult;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.security.Principal;

@Aspect
@Component
public class IdempotencyAspect {

    @Autowired
    private IdempotencyService idempotencyService;

    @Autowired
    private ObjectMapper objectMapper;

    @Around("@annotation(idempotent)")
    public Object handleIdempotency(ProceedingJoinPoint joinPoint, Idempotent idempotent) throws Throwable {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return joinPoint.proceed();
        }

        HttpServletRequest request = attributes.getRequest();
        String rawKey = request.getHeader(idempotent.headerName());

        if (rawKey == null || rawKey.trim().isEmpty()) {
            return joinPoint.proceed();
        }

        // Scope idempotency key by authenticated principal + HTTP method + URI to prevent cross-user response leaks
        String principalScope = resolvePrincipalScope(request);
        String scopedKey = principalScope + "|" + request.getMethod() + "|" + request.getRequestURI() + "|" + rawKey.trim();

        // Hash only business DTO arguments, ignoring servlet/security framework injections
        StringBuilder payloadBuilder = new StringBuilder();
        for (Object arg : joinPoint.getArgs()) {
            if (arg == null || isFrameworkArgument(arg)) {
                continue;
            }
            try {
                payloadBuilder.append(objectMapper.writeValueAsString(arg));
            } catch (Exception e) {
                payloadBuilder.append(arg.toString());
            }
        }
        String requestHash = idempotencyService.computeSha256(payloadBuilder.toString());

        IdempotencyCheckResult checkResult = idempotencyService.checkAndLock(scopedKey, requestHash);

        if (checkResult.getAction() == IdempotencyCheckResult.Action.CONFLICT) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiResponse.error(checkResult.getResponsePayload()));
        }

        if (checkResult.getAction() == IdempotencyCheckResult.Action.CACHED) {
            int status = checkResult.getHttpStatus() != null ? checkResult.getHttpStatus() : 200;
            return ResponseEntity.status(status).body(objectMapper.readValue(checkResult.getResponsePayload(), Object.class));
        }

        try {
            Object result = joinPoint.proceed();

            int httpStatus = 200;
            String jsonPayload;
            if (result instanceof ResponseEntity<?> responseEntity) {
                httpStatus = responseEntity.getStatusCode().value();
                jsonPayload = objectMapper.writeValueAsString(responseEntity.getBody());
            } else {
                jsonPayload = objectMapper.writeValueAsString(result);
            }

            if (httpStatus >= 200 && httpStatus < 300) {
                idempotencyService.markSuccess(scopedKey, httpStatus, jsonPayload);
            } else {
                idempotencyService.markFailed(scopedKey);
            }
            return result;
        } catch (Throwable t) {
            idempotencyService.markFailed(scopedKey);
            throw t;
        }
    }

    private static boolean isFrameworkArgument(Object arg) {
        return (arg instanceof UserDetails)
                || (arg instanceof Principal)
                || (arg instanceof ServletRequest)
                || (arg instanceof ServletResponse)
                || (arg instanceof HttpSession)
                || (arg instanceof BindingResult);
    }

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(IdempotencyAspect.class);

    private static String resolvePrincipalScope(HttpServletRequest request) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && auth.getName() != null && !"anonymousUser".equals(auth.getName())) {
                return "user:" + auth.getName().toLowerCase();
            }
        } catch (Exception ex) {
            log.debug("Could not resolve authenticated principal for idempotency scope: {}", ex.getMessage());
        }
        String ip = request.getRemoteAddr();
        return "anon:" + (ip != null ? ip : "unknown");
    }
}
