package org.ruoyi.chat.support;

/**
 * 标记一个“包装/代理”对象，便于在重试、状态跟踪等场景中解包到最底层对象。
 *
 * <p>典型场景：SseEmitter 被多层包装后，若用对象地址作为 key，会导致同一条流在不同层面无法匹配。</p>
 */
public interface DelegatingEmitter {

    /**
     * 返回被包装/代理的底层对象（通常是原始的 SseEmitter）。
     */
    Object getDelegate();
}

