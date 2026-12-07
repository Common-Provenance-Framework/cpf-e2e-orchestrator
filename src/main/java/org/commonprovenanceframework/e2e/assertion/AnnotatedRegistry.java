package org.commonprovenanceframework.e2e.assertion;

import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;

import java.lang.annotation.Annotation;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

public abstract class AnnotatedRegistry<T, A extends Annotation> {

    private final Map<String, T> byKey = new LinkedHashMap<>();
    private final String kind;
    private final Class<?> contract;
    private final Class<A> annotation;
    private final Function<A, String> keyOf;

    protected AnnotatedRegistry(ObjectProvider<T> beans, String kind, Class<?> contract, Class<A> annotation,
                                Function<A, String> keyOf) {
        this.kind = kind;
        this.contract = contract;
        this.annotation = annotation;
        this.keyOf = keyOf;
        beans.stream().forEach(this::register);
    }

    public Optional<T> find(String key) {
        return Optional.ofNullable(byKey.get(key));
    }

    public Set<String> keys() {
        return Set.copyOf(byKey.keySet());
    }

    private void register(T bean) {
        String key = keyFor(bean);
        T conflicting = byKey.put(key, bean);
        if (conflicting != null) {
            throw new IllegalStateException(String.format(
                    "%s '%s' is declared by both %s and %s",
                    kind, key, conflicting.getClass().getName(), bean.getClass().getName()));
        }
    }

    private String keyFor(T bean) {
        Class<?> declaring = AopUtils.getTargetClass(bean);
        A declaration = AnnotatedElementUtils.findMergedAnnotation(declaring, annotation);
        if (declaration == null) {
            throw new IllegalStateException(String.format(
                    "%s implements %s but is not annotated with @%s",
                    declaring.getName(), contract.getSimpleName(), annotation.getSimpleName()));
        }
        return keyOf.apply(declaration);
    }
}
