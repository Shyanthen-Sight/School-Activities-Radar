package com.campus.radar.view;

import java.util.Scanner;

/**
 * CLI 美化与导航工具：ANSI 颜色、Unicode 框线、表格、清屏、面包屑、分页等待。
 * 所有输出统一走这里，保证三个菜单视觉一致。
 */
public final class Cli {
    // ---- 颜色与样式 ----
    public static final String RESET   = "\u001B[0m";
    public static final String BOLD    = "\u001B[1m";
    public static final String DIM     = "\u001B[2m";
    public static final String CYAN    = "\u001B[36m";
    public static final String GREEN   = "\u001B[32m";
    public static final String RED     = "\u001B[31m";
    public static final String YELLOW  = "\u001B[33m";
    public static final String BLUE    = "\u001B[34m";
    public static final String MAGENTA = "\u001B[35m";

    private static final int W = 54; // 内容区宽度（字符数）

    /** 清屏并把光标移到左上角——每次切换界面调用 */
    public static void clear() {
        System.out.print("\u001B[2J\u001B[H");
        System.out.flush();
    }

    /** 顶部横幅（无副标题） */
    public static void banner(String title) { banner(title, null); }

    /** 顶部横幅 */
    public static void banner(String title, String subtitle) {
        System.out.println();
        System.out.println(BOLD + CYAN + "  ╔" + "═".repeat(W) + "╗" + RESET);
        System.out.println(BOLD + CYAN + "  ║  " + pad(title, W - 2) + "║" + RESET);
        if (subtitle != null && !subtitle.isEmpty()) {
            System.out.println(DIM + CYAN + "  ║  " + pad(subtitle, W - 2) + "║" + RESET);
        }
        System.out.println(BOLD + CYAN + "  ╚" + "═".repeat(W) + "╝" + RESET);
        System.out.println();
    }

    /** 面包屑导航：主菜单 › 活动中心 › 全部活动 */
    public static void breadcrumb(String... path) {
        StringBuilder sb = new StringBuilder("  ");
        for (int i = 0; i < path.length; i++) {
            if (i > 0) sb.append(DIM).append(" › ").append(RESET);
            sb.append(i == path.length - 1 ? BOLD + CYAN + path[i] + RESET : DIM + path[i] + RESET);
        }
        System.out.println(sb);
        System.out.println("  " + DIM + "─".repeat(W) + RESET);
    }

    /** 小标题 */
    public static void section(String s) {
        System.out.println();
        System.out.println(BOLD + "  ▍ " + s + RESET);
    }

    /** 菜单项：编号 + 名称 + 右侧提示 */
    public static void item(String key, String label, String hint) {
        System.out.println("    " + BOLD + CYAN + key + RESET + "  " + pad(label, 24)
                + (hint == null || hint.isEmpty() ? "" : DIM + hint + RESET));
    }

    /** 底部提示栏 */
    public static void footer(String hint) {
        System.out.println();
        System.out.println("  " + DIM + "─".repeat(W) + RESET);
        System.out.println("  " + DIM + hint + RESET);
        System.out.println();
    }

    /** 兼容旧调用（demo 模式） */
    public static void title(String s) { banner(s, null); }

    public static void ok(String s)   { System.out.println(GREEN + "  ✔ " + s + RESET); }
    public static void err(String s)  { System.out.println(RED   + "  ✘ " + s + RESET); }
    public static void info(String s) { System.out.println(YELLOW + "  · " + s + RESET); }
    public static void line(String s) { System.out.println("      " + s); }

    /** 表格输出：自动按显示宽度对齐（中文按 2 列计算） */
    public static void table(String[] headers, String[][] rows) {
        int n = headers.length;
        int[] w = new int[n];
        for (int i = 0; i < n; i++) w[i] = width(headers[i]);
        for (String[] row : rows) {
            for (int i = 0; i < n && i < row.length; i++) {
                w[i] = Math.max(w[i], width(row[i] == null ? "" : row[i]));
            }
        }
        StringBuilder head = new StringBuilder("      ");
        for (int i = 0; i < n; i++) {
            head.append(BOLD).append(pad(headers[i], w[i])).append(RESET);
            if (i < n - 1) head.append("  ");
        }
        System.out.println(head);
        int total = 0;
        for (int x : w) total += x;
        total += 2 * (n - 1);
        System.out.println("      " + DIM + "─".repeat(total) + RESET);
        for (String[] row : rows) {
            StringBuilder r = new StringBuilder("      ");
            for (int i = 0; i < n; i++) {
                r.append(pad(i < row.length && row[i] != null ? row[i] : "", w[i]));
                if (i < n - 1) r.append("  ");
            }
            System.out.println(r);
        }
    }

    /** 等待回车继续（默认提示） */
    public static void pause(Scanner in) { pause(in, null); }

    /** 等待回车继续（复用同一个 Scanner，避免缓冲区冲突；流结束直接返回） */
    public static void pause(Scanner in, String msg) {
        System.out.println();
        System.out.print(DIM + "  " + (msg == null ? "按回车继续…" : msg) + RESET);
        System.out.flush();
        if (in.hasNextLine()) in.nextLine();
    }

    /** 读命令：去空格、转小写；流结束返回 null */
    public static String cmd(Scanner in) {
        String s = readLine(in);
        return s == null ? null : s.trim().toLowerCase();
    }

    /** 读整数：按行读取，非法输入或流结束返回 def，不抛异常 */
    public static int readInt(Scanner in, int def) {
        String s = cmd(in);
        if (s == null) return def;
        try { return Integer.parseInt(s); }
        catch (NumberFormatException e) { return def; }
    }

    /** 读一行文本：流结束返回 null */
    public static String readLine(Scanner in) {
        if (!in.hasNextLine()) return null;
        return in.nextLine();
    }

    /** 按显示宽度右侧补空格（中文/全角算 2） */
    private static String pad(String s, int target) {
        int w = width(s);
        return w >= target ? s : s + " ".repeat(target - w);
    }

    /** 计算终端显示宽度：CJK 与全角符号算 2，其余算 1 */
    private static int width(String s) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            w += (c >= 0x1100 && (c <= 0x115F || c == 0x2329 || c == 0x232A
                    || (c >= 0x2E80 && c <= 0xA4CF && c != 0x303F)
                    || (c >= 0xAC00 && c <= 0xD7A3)
                    || (c >= 0xF900 && c <= 0xFAFF)
                    || (c >= 0xFE10 && c <= 0xFE19)
                    || (c >= 0xFE30 && c <= 0xFE6F)
                    || (c >= 0xFF00 && c <= 0xFF60)
                    || (c >= 0xFFE0 && c <= 0xFFE6))) ? 2 : 1;
        }
        return w;
    }

    private Cli() { }
}
