package org.apache.axis.client.runtime;

/**
 * Modern, typed client interceptor API decoupled from Axis 1.4's Handler
 * and {@code getPastPivot()} lifecycle.
 *
 * <p>Execution follows middleware/decorator semantics:
 * <ul>
 *   <li>{@link #before(AxisClientExchange)} runs in configured order (0 .. n-1).</li>
 *   <li>{@link #after(AxisClientExchange)} runs in reverse order (n-1 .. 0).</li>
 *   <li>{@link #onError(AxisClientExchange, Throwable)} runs in reverse order
 *       for interceptors that entered {@code before} when a failure occurs.</li>
 * </ul>
 */
public interface AxisClientInterceptor {
    String name();

    default void before(AxisClientExchange exchange) throws Exception {
    }

    default void after(AxisClientExchange exchange) throws Exception {
    }

    default void onError(AxisClientExchange exchange, Throwable failure) {
    }
}
