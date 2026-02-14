package org.ruoyi.chat.support;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 失败回调通知器：基于发射器实例（SseEmitter 等对象地址）绑定回调，
 * 避免与业务标识绑定，且能跨线程正确关联。
 */
public class RetryNotifier {

    private static final Map<Integer, Runnable> FAILURE_CALLBACKS = new ConcurrentHashMap<>();

    /**
     * 统一解包：对于代理/包装过的 emitter，始终用最底层 delegate 做 key，
     * 避免因为包装层对象地址不同而导致回调绑定/查询不一致。
     */
    private static Object unwrap(Object obj) {
        Object cur = obj;
        while (cur instanceof DelegatingEmitter delegating) {
            Object next = delegating.getDelegate();
            if (next == null || next == cur) {
                break;
            }
            cur = next;
        }
        return cur;
    }

    private static int keyOf(Object obj) {
        return System.identityHashCode(unwrap(obj));
    }

    public static void setFailureCallback(Object emitterLike, Runnable callback) {
        if (emitterLike == null || callback == null) {
            return;
        }
        FAILURE_CALLBACKS.put(keyOf(emitterLike), callback);
    }

    public static void clear(Object emitterLike) {
        if (emitterLike == null) {
            return;
        }
        FAILURE_CALLBACKS.remove(keyOf(emitterLike));
    }

    public static void notifyFailure(Object emitterLike) {
        if (emitterLike == null) {
            return;
        }
        Runnable cb = FAILURE_CALLBACKS.get(keyOf(emitterLike));
        if (Objects.nonNull(cb)) {
            cb.run();
        }
    }

    public static boolean hasCallback(Object emitterLike) {
        if (emitterLike == null) {
            return false;
        }
        return FAILURE_CALLBACKS.containsKey(keyOf(emitterLike));
    }
}


