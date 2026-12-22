package com.campus.radar.view;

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

    private Cli() { }
}
