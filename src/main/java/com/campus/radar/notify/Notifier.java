package com.campus.radar.notify;

/** 通知输出接口（可插拔） */
public interface Notifier {
    void send(String receiver, String message);
}
