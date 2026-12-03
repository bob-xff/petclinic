package com.petclinic.security.datascope;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * ThreadLocal 数据权限上下文栈，支持嵌套方法声明式覆盖与恢复
 */
public final class DataScopeContext {

    private static final ThreadLocal<Deque<DataScopeRule>> CONTEXT_HOLDER = ThreadLocal.withInitial(ArrayDeque::new);

    private DataScopeContext() {}

    public static void push(DataScopeRule rule) {
        CONTEXT_HOLDER.get().push(rule);
    }

    public static DataScopeRule current() {
        Deque<DataScopeRule> stack = CONTEXT_HOLDER.get();
        return stack.isEmpty() ? null : stack.peek();
    }

    public static void pop() {
        Deque<DataScopeRule> stack = CONTEXT_HOLDER.get();
        if (!stack.isEmpty()) {
            stack.pop();
        }
        if (stack.isEmpty()) {
            CONTEXT_HOLDER.remove();
        }
    }

    public static void clear() {
        CONTEXT_HOLDER.remove();
    }

    public record DataScopeRule(boolean doctorScope, String doctorColumn, boolean ignore) {}
}
