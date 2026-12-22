package com.campus.radar.view;

import java.util.Scanner;

/**
 * CLI 视觉与导航工具（v2 设计）。
 * 设计原则（参考 Rich / Ink / Bubbletea 等现代 TUI 的共性）：
 *  1. 三段式布局：品牌头 header → 内容区 → 底部状态栏 status bar，中间留白呼吸。
 *  2. 语义化配色：颜色承载含义（青=焦点/标题、绿=成功、红=错误、黄=警告、灰=次要），
 *     且每个状态都配图标/文字，不靠颜色单打独斗（色盲友好）。
 *  3. 单线细框 + 字符画分区，克制不花哨；数字右对齐、文本左对齐，竖向成列。
 *  4. 每个界面都能自解释：顶部告诉你"在哪"，底部告诉你"能按什么"。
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

    private static final int W = 60; // 内容区宽度（显示字符数）

    // ---- 语义图标（单宽，避免 emoji 破环对齐）----
    private static final String I_OK   = "✓";
    private static final String I_ERR  = "✗";
    private static final String I_INFO = "·";
    private static final String I_WARN = "!";

    /** 清屏并把光标移到左上角——每次切换界面调用 */
    public static void clear() {
        System.out.print("\u001B[2J\u001B[H");
        System.out.flush();
    }

    /** 顶部品牌头（无副标题） */
    public static void banner(String title) { banner(title, null); }

    /**
     * 顶部品牌头：三行框，标题嵌顶边，副标题独占一行，底边收口。
     * ┌── 标题 ─────────┐
     * │ 副标题          │
     * └─────────────────┘
     */
    public static void banner(String title, String subtitle) {
        System.out.println();
        String top = "  ┌── " + title + " " + repeat("─", Math.max(2, W - 4 - width(title))) + "┐";
        System.out.println(BOLD + CYAN + top + RESET);
        if (subtitle != null && !subtitle.isEmpty()) {
            System.out.println(DIM + CYAN + "  │ " + pad(subtitle, W - 1) + "│" + RESET);
        }
        System.out.println(BOLD + CYAN + "  └" + "─".repeat(W) + "┘" + RESET);
    }

    /** 面包屑导航，标注当前位置；右侧显示系统名 */
    public static void breadcrumb(String... path) {
        StringBuilder sb = new StringBuilder("  " + DIM + "位置 " + RESET);
        for (int i = 0; i < path.length; i++) {
            if (i > 0) sb.append(DIM).append(" › ").append(RESET);
            sb.append(i == path.length - 1 ? BOLD + CYAN + path[i] + RESET : DIM + path[i] + RESET);
        }
        System.out.println(sb);
        System.out.println("  " + DIM + repeat("─", W + 2) + RESET);
    }

    /** 区块小标题：── 标题 ─────────── */
    public static void section(String s) {
        System.out.println();
        System.out.println("  " + BOLD + CYAN + "── " + s + " " + RESET
                + DIM + repeat("─", Math.max(2, W - width(s) - 2)) + RESET);
    }

    /** 菜单项：键帽式编号 [n] + 名称（左对齐）+ 说明（暗色） */
    public static void item(String key, String label, String hint) {
        System.out.println("    " + BOLD + CYAN + "[" + key + "]" + RESET + "  " + pad(label, 22)
                + (hint == null || hint.isEmpty() ? "" : DIM + hint + RESET));
    }

    /** 底部状态栏：左侧可用按键，右侧状态；一行讲清"能按什么 + 现在什么状态" */
    public static void footer(String hint) { footer(hint, null); }

    public static void footer(String hint, String status) {
        System.out.println();
        System.out.println("  " + DIM + repeat("─", W + 2) + RESET);
        System.out.println("  " + DIM + "操作 " + RESET + (hint == null ? "" : hint)
                + (status == null || status.isEmpty() ? ""
                   : DIM + "  │  " + RESET + status));
        System.out.println();
    }

    /** 兼容旧调用（demo 模式） */
    public static void title(String s) { banner(s, null); }

    public static void ok(String s)   { System.out.println(GREEN + "  " + I_OK + " " + s + RESET); }
    public static void err(String s)  { System.out.println(RED   + "  " + I_ERR + " " + s + RESET); }
    public static void info(String s) { System.out.println(CYAN   + "  " + I_INFO + " " + s + RESET); }
    public static void warn(String s) { System.out.println(YELLOW + "  " + I_WARN + " " + s + RESET); }
    public static void line(String s) { System.out.println("      " + s); }

    /** 表格：文本左对齐、数字右对齐（含"分"后缀），表头加粗，中文按 2 列宽计算 */
    public static void table(String[] headers, String[][] rows) {
        int n = headers.length;
        int[] w = new int[n];
        boolean[] numeric = new boolean[n];
        for (int i = 0; i < n; i++) {
            w[i] = width(headers[i]);
            numeric[i] = rows.length > 0;
        }
        for (String[] row : rows) {
            for (int i = 0; i < n && i < row.length; i++) {
                String v = row[i] == null ? "" : row[i];
                w[i] = Math.max(w[i], width(v));
                if (!isNumeric(v)) numeric[i] = false;
            }
        }
        // 表头
        StringBuilder head = new StringBuilder("      ");
        for (int i = 0; i < n; i++) {
            head.append(BOLD).append(numeric[i] ? padLeft(headers[i], w[i]) : pad(headers[i], w[i])).append(RESET);
            if (i < n - 1) head.append("   ");
        }
        System.out.println(head);
        int total = 0;
        for (int x : w) total += x;
        total += 3 * (n - 1);
        System.out.println("      " + DIM + repeat("─", total) + RESET);
        // 数据行
        for (String[] row : rows) {
            StringBuilder r = new StringBuilder("      ");
            for (int i = 0; i < n; i++) {
                String v = i < row.length && row[i] != null ? row[i] : "";
                r.append(numeric[i] ? padLeft(v, w[i]) : pad(v, w[i]));
                if (i < n - 1) r.append("   ");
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

    // ---- 内部工具 ----
    private static String repeat(String s, int n) { return n <= 0 ? "" : s.repeat(n); }

    /** 是否为数值单元格（去掉"分/分."、千分位、正负号后判断） */
    private static boolean isNumeric(String s) {
        if (s == null || s.isEmpty()) return false;
        String t = s.trim().replace(",", "").replace("分", "");
        return t.matches("[+-]?\\d+(\\.\\d+)?");
    }

    /** 按显示宽度右侧补空格（中文/全角算 2） */
    private static String pad(String s, int target) {
        int w = width(s);
        return w >= target ? s : s + " ".repeat(target - w);
    }

    /** 按显示宽度左侧补空格（数字右对齐） */
    private static String padLeft(String s, int target) {
        int w = width(s);
        return w >= target ? s : " ".repeat(target - w) + s;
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
