package com.example.testing

import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.api.extension.InvocationInterceptor
import org.junit.jupiter.api.extension.ReflectiveInvocationContext
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import java.lang.reflect.Method

/** Adapta un `TestRule` de JUnit 4 (p. ej. el de Compose) a una extension de Jupiter. */
class JUnit4RuleExtension<T : TestRule>(val rule: T) : InvocationInterceptor {
    override fun interceptTestMethod(
        invocation: InvocationInterceptor.Invocation<Void?>,
        invocationContext: ReflectiveInvocationContext<Method>,
        context: ExtensionContext
    ) {
        val description = Description.createTestDescription(
            context.requiredTestClass,
            context.requiredTestMethod.name
        )
        rule.apply(object : Statement() {
            override fun evaluate() { invocation.proceed() }
        }, description).evaluate()
    }
}
