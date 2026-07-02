package org.egovframe.boot.accesslog.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 개인정보를 처리하는 메서드에 붙여 접속기록을 자동으로 남기도록 표시하는 애너테이션.
 *
 * {@code task}는 개인정보보호법 시행령이 요구하는 "수행업무"에 해당하는 고정 문자열이고,
 * {@code subjectIdExpression}은 메서드 인자에서 정보주체 식별자를 뽑아내는 SpEL이다.
 * 정보주체 식별자가 메서드 인자만으로 표현되지 않는 경우(예: 반환값에서 추출해야 하는 경우)는
 * 현재 범위 밖이며, 비어 있으면 {@code subjectId}는 기록되지 않는다(null).
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface EgovAccessLog {

    /**
     * 수행업무명. 접속기록에 그대로 기록되는 고정 문자열이다.
     */
    String task();

    /**
     * 정보주체 식별자를 메서드 인자로부터 추출하는 SpEL 표현식(예: {@code "#memberId"}).
     * 비어 있으면 subjectId는 null로 기록된다.
     */
    String subjectIdExpression() default "";
}
