package com.yantuji.diagnose;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 附录 B：message_template 的占位符由求值器在生成结果时填充，并同步写入 evidence_json。 */
public final class TemplateRenderer {

    private static final Pattern SLOT = Pattern.compile("\\{([A-Za-z0-9_]+)\\}");

    private TemplateRenderer() {
    }

    public static String render(String template, Map<String, String> vars) {
        Matcher matcher = SLOT.matcher(template);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = vars.get(key);
            if (value == null) {
                throw new IllegalArgumentException("模板变量未提供: {" + key + "}");
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /** 整数值不显示小数尾巴，其余保留两位小数，保证文案可读且可复现。 */
    public static String number(double value) {
        return value == Math.rint(value)
                ? String.valueOf((long) value)
                : String.format(Locale.ROOT, "%.2f", value);
    }
}
