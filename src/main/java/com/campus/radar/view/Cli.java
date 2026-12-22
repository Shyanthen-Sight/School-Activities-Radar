package com.campus.radar.view;

import java.util.Scanner;

/**
 * CLI 视觉与导航工具（v3 · Catppuccin Mocha 配色）。
 * 设计原则（参考 Rich / Ink / Bubbletea 等现代 TUI 的共性）：
 *  1. 三段式布局：品牌头 header → 内容区 → 底部状态栏 status bar，中间留白呼吸。
 *  2. 语义化配色：颜色承载含义（蓝=焦点/标题、青=区块、绿=成功、红=错误、黄=警告、
 *     紫=强调、灰=次要），且每个状态都配图标/文字，不靠颜色单打独斗（色盲友好）。
 *  3. 单线细框 + 字符画分区，克制不花哨；数字右对齐、文本左对齐，竖向成列。
 *  4. 每个界面都能自解释：顶部告诉你"在哪"，底部告诉你"能按什么"。
 * 配色取自 Catppuccin Mocha 主题，映射到 ANSI 256 色以兼容主流终端。
 */
public final class Cli {
    // ---- 基础 ANSI 属性 ----
    public static final String RESET = "\u001B[0m";
    public static final String BOLD  = "\u001B[1m";
    public static final String DIM   = "\u001B[2m";

    // ---- Catppuccin Mocha → ANSI 256 色 ----
    private static String fg(int n) { return "\u001B[38;5;" + n + "m"; }
    public static final String BLUE    = fg(111); // #89b4fa 标题/焦点
    public static final String TEAL    = fg(116); // #94e2d5 区块/青
    public static final String TEXT    = fg(189); // #cdd6f4 正文（柔和，非纯白）
    public static final String SUBTXT  = fg(146); // #a6adc8 次要信息
    public static final String GREEN   = fg(151); // #a6e3a1 成功
    public static final String YELLOW  = fg(223); // #f9e2af 警告
    public static final String RED     = fg(211); // #f38ba8 错误
    public static final String MAUVE   = fg(183); // #cba6f7 强调/紫
    public static final String SURFACE = fg(239); // #45475a 边框/分隔线

    // 兼容旧别名
    public static final String CYAN    = TEAL;
    public static final String MAGENTA = MAUVE;

    private static final int W = 60; // 内容区宽度（显示字符数）
    private static final int CHART_LABEL_W = 10; // 图表标签列最小显示宽度（中文按 2 计）
    private static final int CHART_TEXT_W  = 6;  // 图表数值列最小显示宽度

    // ---- 语义图标（单宽，避免 emoji 破环对齐）----
    private static final String I_OK   = "✓";
    private static final String I_ERR  = "✗";
    private static final String I_INFO = "·";
    private static final String I_WARN = "!";

    /**
     * 清屏并把光标移到左上角——每次切换界面调用。
     * 2J 清可视屏、3J 清滚动缓冲区、H 归位：三者结合确保旧菜单不会残留，
     * 即便终端开了滚动回滚也只显示当前界面。
     */
    public static void clear() {
        System.out.print("\u001B[2J\u001B[3J\u001B[H");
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
        System.out.println(BOLD + BLUE + top + RESET);
        if (subtitle != null && !subtitle.isEmpty()) {
            System.out.println(DIM + SUBTXT + "  │ " + pad(subtitle, W - 1) + "│" + RESET);
        }
        System.out.println(BLUE + "  └" + "─".repeat(W) + "┘" + RESET);
    }

    /** 面包屑导航，标注当前位置；用细线区分隔 */
    public static void breadcrumb(String... path) {
        StringBuilder sb = new StringBuilder("  " + DIM + SUBTXT + "位置 " + RESET);
        for (int i = 0; i < path.length; i++) {
            if (i > 0) sb.append(SURFACE).append(" › ").append(RESET);
            sb.append(i == path.length - 1 ? BOLD + BLUE + path[i] + RESET : SUBTXT + path[i] + RESET);
        }
        System.out.println(sb);
        System.out.println("  " + SURFACE + repeat("─", W + 2) + RESET);
    }

    /** 区块小标题：── 标题 ───────────（青色） */
    public static void section(String s) {
        System.out.println();
        System.out.println("  " + BOLD + TEAL + "── " + s + " " + RESET
                + SURFACE + repeat("─", Math.max(2, W - width(s) - 2)) + RESET);
    }

    /**
     * 菜单项：键帽式编号 [n]（紫）+ 名称（正文）+ 说明（暗色）。
     * 编号帽固定宽度，保证 [1] 与 [10] 的名称/说明左边界严格对齐；
     * 名称列固定宽度，说明列起点一致。
     */
    public static void item(String key, String label, String hint) {
        String cap = pad("[" + key + "]", 4); // 单/双位编号统一占 4 列
        System.out.println("    " + BOLD + MAUVE + cap + RESET + "  "
                + TEXT + pad(label, 22) + RESET
                + (hint == null || hint.isEmpty() ? "" : "  " + DIM + SUBTXT + hint + RESET));
    }

    /** 底部状态栏：左侧可用按键，右侧状态；一行讲清"能按什么 + 现在什么状态" */
    public static void footer(String hint) { footer(hint, null); }

    public static void footer(String hint, String status) {
        System.out.println();
        System.out.println("  " + SURFACE + repeat("─", W + 2) + RESET);
        String left = "操作 " + (hint == null ? "" : hint);
        if (status == null || status.isEmpty()) {
            System.out.println("  " + DIM + SURFACE + left + RESET);
        } else {
            int inner = W + 2;                    // 框内内容宽度，与分隔线等宽
            int leftW = width(left);
            int rightW = width(status);
            int gap = inner - leftW - rightW;
            if (gap >= 2) {
                // 单行：左操作提示，右状态右对齐到框线右端
                System.out.println("  " + DIM + SURFACE + left + RESET
                        + " ".repeat(gap) + SUBTXT + status + RESET);
            } else {
                // 状态过长：提示独占一行，状态右对齐另起一行，绝不撑破框线
                System.out.println("  " + DIM + SURFACE + left + RESET);
                System.out.println("  " + SUBTXT + " ".repeat(Math.max(0, inner - rightW)) + status + RESET);
            }
        }
        System.out.println();
    }

    /** 兼容旧调用（demo 模式） */
    public static void title(String s) { banner(s, null); }

    public static void ok(String s)   { System.out.println(GREEN  + "  " + I_OK   + " " + s + RESET); }
    public static void err(String s)  { System.out.println(RED    + "  " + I_ERR  + " " + s + RESET); }
    public static void info(String s) { System.out.println(BLUE   + "  " + I_INFO + " " + s + RESET); }
    public static void warn(String s) { System.out.println(YELLOW + "  " + I_WARN + " " + s + RESET); }
    public static void line(String s) { System.out.println("      " + TEXT + s + RESET); }

    /** 表格：文本左对齐、数字右对齐（含"分"后缀），表头加粗蓝色，中文按 2 列宽计算 */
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
        StringBuilder head = new StringBuilder("      " + BOLD + BLUE);
        for (int i = 0; i < n; i++) {
            head.append(numeric[i] ? padLeft(headers[i], w[i]) : pad(headers[i], w[i]));
            if (i < n - 1) head.append("   ");
        }
        System.out.println(head.append(RESET));
        int total = 0;
        for (int x : w) total += x;
        total += 3 * (n - 1);
        System.out.println("      " + SURFACE + repeat("─", total) + RESET);
        // 数据行
        for (String[] row : rows) {
            StringBuilder r = new StringBuilder("      " + TEXT);
            for (int i = 0; i < n; i++) {
                String v = i < row.length && row[i] != null ? row[i] : "";
                r.append(numeric[i] ? padLeft(v, w[i]) : pad(v, w[i]));
                if (i < n - 1) r.append("   ");
            }
            System.out.println(r.append(RESET));
        }
    }

    /**
     * 键值对列表：标签列等宽对齐，值紧随其后。适合详情页（如学生档案），
     * 避免横向多列表格因单个长字段（如班级名）撑破边框、表头与数据错位。
     * emphasizeLast=true 时最后一行加分隔线并高亮（用于合计）。
     */
    public static void keyValue(String[][] pairs) { keyValue(pairs, false); }

    public static void keyValue(String[][] pairs, boolean emphasizeLast) {
        int labelW = 0;
        int valueW = 0;
        for (String[] p : pairs) {
            labelW = Math.max(labelW, width(p[0]));
            valueW = Math.max(valueW, width(p[1] == null ? "—" : p[1]));
        }
        labelW += 2;
        // 分隔线宽度 = 标签列 + 值列最大宽，与整行内容右边界齐平
        int lineW = Math.min(W, labelW + valueW);
        for (int i = 0; i < pairs.length; i++) {
            boolean em = emphasizeLast && i == pairs.length - 1;
            if (em) {
                System.out.println("      " + SURFACE + "─".repeat(lineW) + RESET);
            }
            System.out.println("      " + (em ? BOLD + GREEN : SUBTXT) + pad(pairs[i][0], labelW)
                    + (em ? BOLD + GREEN : TEXT) + (pairs[i][1] == null ? "—" : pairs[i][1]) + RESET);
        }
    }

    /**
     * 横向条形图。labels/values/texts 一一对应，max 为满格刻度值。
     * colors 每行一个 ANSI 色（可传 null 用单色），track=true 时尾部用 ░ 补足到满格。
     * 布局：标签列统一宽 + 刻度行 + 条形列 + 数值列右对齐，中文按显示宽度补齐。
     */
    public static void barChart(String[] labels, double[] values, String[] texts,
                                double max, int barWidth, String[] colors, boolean track) {
        int labelW = 0, textW = 0;
        for (String l : labels) labelW = Math.max(labelW, width(l));
        for (String t : texts) textW = Math.max(textW, width(t));
        labelW = Math.max(labelW + 2, CHART_LABEL_W);
        textW = Math.max(textW, CHART_TEXT_W);

        // 刻度行：0 在左、最大值右对齐，和条形列起点严格对齐
        String maxText = chartMax(max);
        int gap = Math.max(1, barWidth - 1 - width(maxText));
        System.out.println("      " + DIM + SUBTXT + pad("刻度", labelW) + RESET
                + SURFACE + " │ " + TEXT + "0" + " ".repeat(gap) + maxText + RESET);

        for (int i = 0; i < labels.length; i++) {
            double ratio = max <= 0 ? 0 : values[i] / max;
            ratio = Math.max(0, Math.min(1, ratio));
            int filled = (int) Math.round(ratio * barWidth);
            String color = colors == null ? BLUE : colors[i % colors.length];
            StringBuilder bar = new StringBuilder(color);
            bar.append(repeat("█", filled));
            if (track) bar.append(SURFACE).append(repeat("░", barWidth - filled));
            bar.append(RESET);
            System.out.println("      " + SUBTXT + pad(labels[i], labelW) + RESET
                    + " │ " + bar + " " + TEXT + padLeft(texts[i], textW) + RESET);
        }
    }

    /**
     * 成对条形图：每个标签两行（我的值 / 平均值），共用同一刻度，便于直接对比。
     * 我的值用 █ + 蓝，平均值用 ▒ + 青，░ 表示距满格剩余。
     */
    public static void compareChart(String[] labels, double[] mine, double[] avg,
                                    String[] mineTexts, String[] avgTexts,
                                    double max, int barWidth) {
        int labelW = 0, textW = 0;
        for (String l : labels) labelW = Math.max(labelW, width(l));
        for (int i = 0; i < labels.length; i++) {
            textW = Math.max(textW, width(mineTexts[i]));
            textW = Math.max(textW, width(avgTexts[i]));
        }
        labelW = Math.max(labelW + 2, CHART_LABEL_W);
        textW = Math.max(textW, CHART_TEXT_W);

        String maxText = chartMax(max);
        int gap = Math.max(1, barWidth - 1 - width(maxText));
        System.out.println("      " + DIM + SUBTXT + pad("类别", labelW) + RESET
                + SURFACE + "   │ " + TEXT + "0" + " ".repeat(gap) + maxText + RESET);

        for (int i = 0; i < labels.length; i++) {
            System.out.println("      " + SUBTXT + pad(labels[i], labelW) + RESET
                    + BOLD + BLUE + " 我│ " + RESET
                    + chartBar(mine[i], max, barWidth, BLUE, "█")
                    + " " + TEXT + padLeft(mineTexts[i], textW) + RESET);
            System.out.println("      " + SUBTXT + pad("", labelW) + RESET
                    + DIM + TEAL + " 均│ " + RESET
                    + chartBar(avg[i], max, barWidth, TEAL, "▒")
                    + " " + TEXT + padLeft(avgTexts[i], textW) + RESET);
            if (i < labels.length - 1) System.out.println();
        }
    }

    /** 单条满格轨道条：实际值用 fill 填充，剩余用 ░ 补足 */
    private static String chartBar(double value, double max, int barWidth,
                                   String color, String fill) {
        double ratio = max <= 0 ? 0 : value / max;
        ratio = Math.max(0, Math.min(1, ratio));
        int filled = (int) Math.round(ratio * barWidth);
        return new StringBuilder(color).append(repeat(fill, filled))
                .append(SURFACE).append(repeat("░", barWidth - filled))
                .append(RESET).toString();
    }

    /** 成对图标注：与成对条形列左对齐（比单条图多 2 列系列标记） */
    public static void compareNote(String tag, String text) {
        System.out.println("      " + DIM + SUBTXT + pad("", CHART_LABEL_W + 5)
                + "[" + tag + "] " + text + RESET);
    }

    /** 图表标注：与条形列左对齐，tag 用方括号突出（图例 / 口径 / 分组） */
    public static void chartNote(String tag, String text) {
        System.out.println("      " + DIM + SUBTXT + pad("", CHART_LABEL_W + 3)
                + "[" + tag + "] " + text + RESET);
    }

    /** 图表刻度最大值：整数不带小数，非整数保留两位 */
    private static String chartMax(double max) {
        if (Math.abs(max - Math.rint(max)) < 1e-9 && Math.abs(max) < 1_000_000) {
            return String.valueOf((long) Math.rint(max));
        }
        return String.format("%.2f", max);
    }

    /**
     * 带边框的单行输入：顶边标题框 + 输入行（左右框线）+ 底边收口。
     * 三段边框显示宽度严格一致；先画出完整输入框，再把光标移回输入起点，
     * 避免“输入时框线缺右边/底边、回车后又多一行空白”的显示错位。
     */
    public static String input(Scanner in, String label) {
        int boxW = W + 2;                               // 与 banner / breadcrumb 同宽（含 2 空格缩进共 64 列）
        int labelW = width(label);
        int topDashes = Math.max(2, boxW - labelW - 5); // 顶边：┌─ 标签 ─…┐ 总宽 = boxW
        int inner = boxW - 4;                           // 输入区：│ 内文 │ 总宽 = boxW

        System.out.println(BOLD + BLUE + "  ┌─ " + label + " "
                + repeat("─", topDashes) + "┐" + RESET);
        // 预留输入区并画完整边框（底边在输入前就画好）
        System.out.println(BLUE + "  │ " + TEXT + " ".repeat(inner)
                + RESET + BLUE + " │" + RESET + TEXT);
        System.out.println(BLUE + "  └" + "─".repeat(boxW - 2) + "┘" + RESET);

        // 光标回到输入行起点（上移 2 行、右移 4 列：2 空格 + │ + 空格）
        System.out.print("\u001B[2A\u001B[4C");
        System.out.flush();

        String s = readLine(in);

        // 回车后光标落在底边行，下移一行再继续后续输出，避免覆盖底边框
        System.out.print(RESET + "\u001B[1B");
        System.out.flush();
        return s;
    }

    /** 等待回车继续（默认提示） */
    public static void pause(Scanner in) { pause(in, null); }

    /** 等待回车继续（复用同一个 Scanner，避免缓冲区冲突；流结束直接返回） */
    public static void pause(Scanner in, String msg) {
        System.out.println();
        System.out.print(DIM + SUBTXT + "  " + (msg == null ? "按回车继续…" : msg) + RESET);
        System.out.flush();
        if (in.hasNextLine()) in.nextLine();
    }

    /** 读命令：去空格、转小写；流结束返回 null */
    public static String cmd(Scanner in) {
        String s = readLine(in);
        return s == null ? null : s.trim().toLowerCase();
    }

    /** 带边框的命令输入：显示“请输入…”提示框，读取后去空格、转小写 */
    public static String promptCmd(Scanner in, String label) {
        String s = input(in, label);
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
