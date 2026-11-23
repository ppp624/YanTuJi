package com.yantuji.diagnose;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * D-08 / D-10：零依赖的轻量断言框架，替代 JUnit 5 的参数化测试。
 * 每条用例真实执行、逐条打印 PASS/FAIL、耗时与断言数；任一失败以非零码退出。
 * 本文件的输出即为 test.md 的证据，不从文档里手写结果。
 */
public final class TestRunner {

    public interface TestCase {
        void execute(Assert a) throws Exception;
    }

    public static final class Assert {
        private int count;

        public void eq(String what, Object expected, Object actual) {
            count++;
            if (!Objects.equals(expected, actual)) {
                throw new AssertionError(what + " | 期望=" + expected + " 实际=" + actual);
            }
        }

        public void eqDouble(String what, double expected, double actual) {
            eq(what, true, Math.abs(expected - actual) < 1e-9);
        }

        public void isTrue(String what, boolean actual) {
            eq(what, true, actual);
        }

        public void isFalse(String what, boolean actual) {
            eq(what, false, actual);
        }

        public void isNull(String what, Object actual) {
            eq(what, true, actual == null);
        }

        public void notNull(String what, Object actual) {
            eq(what, false, actual == null);
        }

        public void fail(String message) {
            count++;
            throw new AssertionError(message);
        }

        public int assertions() {
            return count;
        }
    }

    private record Entry(String id, String title, boolean passed, long millis,
                         int assertions, String detail) {
    }

    private final List<Entry> entries = new ArrayList<>();
    private final long startedAt = System.currentTimeMillis();

    public void run(String id, String title, TestCase testCase) {
        long t0 = System.nanoTime();
        Assert assertion = new Assert();
        boolean passed = true;
        String detail = "";
        try {
            testCase.execute(assertion);
        } catch (Throwable ex) {
            passed = false;
            detail = ex.getClass().getSimpleName() + ": " + ex.getMessage();
        }
        long millis = (System.nanoTime() - t0) / 1_000_000L;
        entries.add(new Entry(id, title, passed, millis, assertion.assertions(), detail));
        System.out.printf(Locale.ROOT, "[%s] %-34s %s  (%d ms, %d 断言)%n",
                id, title, passed ? "PASS" : "FAIL", millis, assertion.assertions());
        if (!passed) {
            System.out.println("        └─ " + detail);
        }
    }

    public int total() {
        return entries.size();
    }

    public int failures() {
        return (int) entries.stream().filter(e -> !e.passed()).count();
    }

    public int assertions() {
        return entries.stream().mapToInt(Entry::assertions).sum();
    }

    public void printSummary() {
        System.out.println("================================================================");
        System.out.printf(Locale.ROOT,
                "汇总: 用例 %d | 通过 %d | 失败 %d | 断言 %d | 总耗时 %d ms%n",
                total(), total() - failures(), failures(), assertions(),
                System.currentTimeMillis() - startedAt);
        System.out.println("================================================================");
        if (failures() == 0) {
            System.out.println("RESULT: ALL PASS");
        } else {
            System.out.println("RESULT: FAILED (" + failures() + ")");
            entries.stream().filter(e -> !e.passed())
                    .forEach(e -> System.out.println("  " + e.id() + " " + e.title() + " -> " + e.detail()));
        }
    }

    public int exitCode() {
        return failures() == 0 ? 0 : 1;
    }
}
