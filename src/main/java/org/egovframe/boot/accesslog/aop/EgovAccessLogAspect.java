package org.egovframe.boot.accesslog.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.egovframe.boot.accesslog.annotation.EgovAccessLog;
import org.egovframe.boot.accesslog.model.EgovAccessLogIntegrityChainer;
import org.egovframe.boot.accesslog.model.EgovAccessLogRecord;
import org.egovframe.boot.accesslog.model.EgovAccessLogResultStatus;
import org.egovframe.boot.accesslog.store.EgovAccessLogStore;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.Expression;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.util.ClassUtils;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;
import java.time.Instant;

/**
 * {@link EgovAccessLog}가 붙은 메서드 호출을 가로채 접속기록을 남기는 애스펙트.
 *
 * 정보주체 식별자는 SpEL(메서드 파라미터 이름 기준 변수 바인딩)로, 접속자는
 * {@link EgovAccessLogActorResolver} 전략으로, 접속 IP는 현재 스레드에 바인딩된
 * {@code ServletRequestAttributes}로부터 얻는다. 로깅이 부가 관심사인 만큼, 원본
 * 메서드가 예외를 던지면 결과 상태를 FAILURE로 남긴 뒤 예외를 그대로 다시 던져
 * 비즈니스 흐름에 영향을 주지 않는다.
 *
 * spring-web은 이 스타터의 선택적 의존성이라, 배치처럼 웹 요청 컨텍스트 자체가 없는
 * 소비자 프로젝트라면 클래스패스에 없을 수 있다. {@code RequestContextHolder}에 대한 직접
 * 참조를 {@link ServletClientIpResolver}로 격리해 spring-web이 없는 환경에서도
 * {@code NoClassDefFoundError} 없이 clientIp를 null로 안전하게 폴백한다.
 */
@Aspect
public class EgovAccessLogAspect {

    private static final String REQUEST_CONTEXT_HOLDER_CLASS =
            "org.springframework.web.context.request.RequestContextHolder";

    private final EgovAccessLogStore store;
    private final EgovAccessLogActorResolver actorResolver;
    private final EgovAccessLogIntegrityChainer chainer = new EgovAccessLogIntegrityChainer();
    private final SpelExpressionParser spelParser = new SpelExpressionParser();
    private final ParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();
    private final boolean servletContextAvailable =
            ClassUtils.isPresent(REQUEST_CONTEXT_HOLDER_CLASS, getClass().getClassLoader());

    public EgovAccessLogAspect(EgovAccessLogStore store, EgovAccessLogActorResolver actorResolver) {
        this.store = store;
        this.actorResolver = actorResolver;
    }

    /**
     * {@link EgovAccessLog}가 붙은 메서드를 가로채 접속기록을 구성·적재한다.
     *
     * @param pjp           가로챈 메서드 호출
     * @param egovAccessLog 대상 메서드에 붙은 애너테이션
     * @return 원본 메서드 호출의 반환값
     * @throws Throwable 원본 메서드 호출에서 발생한 예외를 접속기록에 FAILURE로 남긴 뒤 그대로 재전파
     */
    @Around(value = "@annotation(egovAccessLog)", argNames = "pjp,egovAccessLog")
    public Object around(ProceedingJoinPoint pjp, EgovAccessLog egovAccessLog) throws Throwable {
        MethodSignature signature = (MethodSignature) pjp.getSignature();
        Method method = signature.getMethod();

        Instant accessDateTime = Instant.now();
        String actorId = actorResolver.resolveActorId();
        String clientIp = resolveClientIp();
        String subjectId = resolveSubjectId(egovAccessLog.subjectIdExpression(), method, pjp.getArgs());
        String targetMethod = signature.getDeclaringType().getSimpleName() + "." + signature.getName();

        EgovAccessLogResultStatus resultStatus = EgovAccessLogResultStatus.SUCCESS;
        try {
            return pjp.proceed();
        } catch (Throwable t) {
            resultStatus = EgovAccessLogResultStatus.FAILURE;
            throw t;
        } finally {
            recordAccess(actorId, accessDateTime, clientIp, subjectId, egovAccessLog.task(), targetMethod, resultStatus);
        }
    }

    private void recordAccess(String actorId, Instant accessDateTime, String clientIp, String subjectId,
            String task, String targetMethod, EgovAccessLogResultStatus resultStatus) {
        String previousHash = store.lastHash();
        String recordHash = chainer.computeHash(previousHash, actorId, accessDateTime, clientIp, subjectId,
                task, targetMethod, resultStatus);
        store.save(new EgovAccessLogRecord(actorId, accessDateTime, clientIp, subjectId, task, targetMethod,
                resultStatus, previousHash, recordHash));
    }

    private String resolveSubjectId(String expression, Method method, Object[] args) {
        if (!StringUtils.hasText(expression)) {
            return null;
        }
        StandardEvaluationContext evaluationContext = new StandardEvaluationContext();
        String[] parameterNames = parameterNameDiscoverer.getParameterNames(method);
        if (parameterNames != null) {
            for (int i = 0; i < parameterNames.length && i < args.length; i++) {
                evaluationContext.setVariable(parameterNames[i], args[i]);
            }
        }
        Expression spelExpression = spelParser.parseExpression(expression);
        Object value = spelExpression.getValue(evaluationContext);
        return value == null ? null : value.toString();
    }

    private String resolveClientIp() {
        if (!servletContextAvailable) {
            return null;
        }
        return ServletClientIpResolver.resolveClientIp();
    }

    private static final class ServletClientIpResolver {

        static String resolveClientIp() {
            org.springframework.web.context.request.RequestAttributes requestAttributes =
                    org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
            if (requestAttributes instanceof org.springframework.web.context.request.ServletRequestAttributes servletRequestAttributes) {
                return servletRequestAttributes.getRequest().getRemoteAddr();
            }
            return null;
        }
    }
}
