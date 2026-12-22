package com.campus.radar.view;

import java.util.InputMismatchException;
import java.util.Scanner;

/** CLI 美化工具（飞书代码块 5：ANSI 转义 + Unicode 框线） */
public final class Cli {
    public static final String RESET = "\u001B[0m";
    public static final String CYAN  = "\u001B[36m";
    public static final String GREEN = "\u001B[32m";
    public static final String RED   = "\u001B[31m";
    public static final String YELLOW = "\u001B[33m";

    public static void title(String s) { System.out.println(CYAN + "╔══ " + s + " ═══╗" + RESET); }
    public static void ok(String s)    { System.out.println(GREEN + "✔ " + s + RESET); }
    public static void err(String s)   { System.out.println(RED   + "✘ " + s + RESET); }
    public static void info(String s)  { System.out.println(YELLOW + "· " + s + RESET); }
    public static void line(String s)  { System.out.println("  " + s); }

    /**
     * 读一个整数：按行读取，避免 next() 把非法 token 留在缓冲区导致连锁崩溃。
     * 非法输入或流结束返回 def，不抛异常。
     */
    public static int readInt(Scanner in, int def) {
        String s = readLine(in);
        if (s == null) return def;
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { return def; }
    }

    /** 读一行文本：流结束返回 null，空行返回空串，不抛异常。 */
    public static String readLine(Scanner in) {
        if (!in.hasNextLine()) return null;
        return in.nextLine();
    }

    private Cli() { }
}
