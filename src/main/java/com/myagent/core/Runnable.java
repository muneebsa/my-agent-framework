package com.myagent.core;

/**
 * Core abstraction for all invokable components.
 * Every component in the framework implements this interface.
 *
 * @author Muneeb Ahmad
 */
@FunctionalInterface
public interface Runnable<I, O> {

    /**
     * Invoke this runnable with the given input.
     */
    O invoke(I input);

    /**
     * Create a Runnable from a lambda.
     */
    static <I, O> Runnable<I, O> of(java.util.function.Function<I, O> fn) {
        return fn::apply;
    }
}
