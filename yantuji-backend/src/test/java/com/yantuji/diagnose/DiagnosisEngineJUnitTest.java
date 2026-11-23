package com.yantuji.diagnose;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class DiagnosisEngineJUnitTest {

    private static final DiagnosisEngineTest LEGACY = new DiagnosisEngineTest();

    static Stream<Arguments> cases() {
        return Stream.of(
                Arguments.of("TC-01", "指标恰好等于阈值的边界语义"),
                Arguments.of("TC-02", "窗口内无任何数据不误报"),
                Arguments.of("TC-03", "连续下滑中间夹一次上升"),
                Arguments.of("TC-04", "enabled=false 的规则被跳过"),
                Arguments.of("TC-05", "23:50 与次日 00:30 同一业务日"),
                Arguments.of("TC-06", "100/150 分制统一按得分率"),
                Arguments.of("TC-07", "原始指标改动后证据快照不变"),
                Arguments.of("TC-08", "同一业务日重复执行幂等"),
                Arguments.of("TC-09", "priority 升序且同键不重复"),
                Arguments.of("TC-10", "种子数据四条内置规则全命中"),
                Arguments.of("TC-11", "运行时插入第 5 条规则即生效"),
                Arguments.of("TC-12", "章节错题 6 / 5 的 GTE 边界"),
                Arguments.of("TC-13", "scope=SUBJECT 多科目无误报"),
                Arguments.of("TC-14", "模板占位符全部渲染为实值"),
                Arguments.of("TC-15", "30 天窗口排除第 31 天数据"),
                Arguments.of("TC-16", "severity 映射 WARN/INFO/ERROR"),
                Arguments.of("TC-17", "时长极高不构成隐藏条件"),
                Arguments.of("TC-18", "单规则异常隔离且其余照常")
        );
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("cases")
    @DisplayName("NFR-M-03 诊断规则参数化用例（18 条）")
    void runCase(String id, String title) {
        assertDoesNotThrow(() -> LEGACY.runCase(id, new TestRunner.Assert()), id + " " + title);
    }
}
