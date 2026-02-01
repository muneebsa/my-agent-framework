package com.myagent.tools;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to mark a method as a tool that can be called by agents.
 *
 * @author Muneeb Ahmad
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Tool {

    /**
     * The name of the tool. Defaults to the method name.
     */
    String name() default "";

    /**
     * Description of what the tool does.
     */
    String description();
}
