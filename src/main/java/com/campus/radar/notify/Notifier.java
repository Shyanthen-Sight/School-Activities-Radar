package com.campus.radar.notify;

/** 通知输出接口（飞书第四章 Notifier，可插拔） */
public interface Notifier {
    void send(String receiver, String message);
}
