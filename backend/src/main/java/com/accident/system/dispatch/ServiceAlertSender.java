package com.accident.system.dispatch;

// DispatchServiceImpl only knows this interface, so swapping is easy.
public interface ServiceAlertSender {

    boolean isOnline(Long serviceId);

    void alert(Long serviceId, Object payload);
}