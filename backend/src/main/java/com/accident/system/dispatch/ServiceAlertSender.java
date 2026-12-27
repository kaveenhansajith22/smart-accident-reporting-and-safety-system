package com.accident.system.dispatch;

// Stand-in for D's AlertService until it exists.
// DispatchServiceImpl only knows this interface, so swapping is easy.
public interface ServiceAlertSender {

    void alert(Long serviceId, Object payload);
}