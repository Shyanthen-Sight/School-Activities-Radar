package com.campus.radar.notify;

/** 控制台通知实现（CLI 场景下直接打印） */
public class ConsoleNotifier implements Notifier {
    @Override
    public void send(String receiver, String message) {
        System.out.println("【提醒→" + receiver + "】" + message);
    }
}
