package com.yantuji.diagnose;

/**
 * D-03：SRS V1.1 附录 B 使用符号 "<" 与 ">="，此处映射为 LT / GTE，
 * 并补充 GT / LTE / EQ 供新增规则使用。比较语义集中在本枚举，是 TC-01 的唯一实现处。
 */
public enum Operator {
    LT("<") {
        @Override
        public boolean matches(double value, double threshold) {
            return value < threshold;
        }
    },
    GT(">") {
        @Override
        public boolean matches(double value, double threshold) {
            return value > threshold;
        }
    },
    LTE("<=") {
        @Override
        public boolean matches(double value, double threshold) {
            return value <= threshold;
        }
    },
    GTE(">=") {
        @Override
        public boolean matches(double value, double threshold) {
            return value >= threshold;
        }
    },
    EQ("==") {
        @Override
        public boolean matches(double value, double threshold) {
            return Double.compare(value, threshold) == 0;
        }
    };

    private final String symbol;

    Operator(String symbol) {
        this.symbol = symbol;
    }

    public String symbol() {
        return symbol;
    }

    public abstract boolean matches(double value, double threshold);
}
