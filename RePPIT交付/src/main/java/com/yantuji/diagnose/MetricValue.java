package com.yantuji.diagnose;

/**
 * 指标值。NO_VALUE 与「数值 0」严格区分：
 * UC-12 异常 E2 要求窗口内无数据时不产生诊断、不抛异常、不写空结果，
 * 若把无数据当成 0，「得分率下滑」类规则就会误报。
 */
public final class MetricValue {

    private static final MetricValue NO_VALUE = new MetricValue(0.0d, false);

    private final double value;
    private final boolean present;

    private MetricValue(double value, boolean present) {
        this.value = value;
        this.present = present;
    }

    public static MetricValue present(double value) {
        return new MetricValue(value, true);
    }

    public static MetricValue noValue() {
        return NO_VALUE;
    }

    public boolean isPresent() {
        return present;
    }

    public double value() {
        if (!present) {
            throw new IllegalStateException("NO_VALUE 没有可读数值，请先调用 isPresent()");
        }
        return value;
    }

    @Override
    public String toString() {
        return present ? String.valueOf(value) : "NO_VALUE";
    }
}
