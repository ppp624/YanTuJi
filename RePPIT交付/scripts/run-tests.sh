#!/usr/bin/env bash
# RePPIT Implement/Test 一键复现：编译 → 执行 18 条表驱动用例 → 源码约束扫描
# 用法：bash scripts/run-tests.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"                       # Windows javac 只认相对路径或 Windows 风格绝对路径

mkdir -p build/classes       # 不做目录清理：javac 覆盖同名 .class，日志用 > 截断重写

find src/main/java src/test/java -name '*.java' -print | sort > build/sources.txt
echo "== 编译 =="
java -version 2>&1 | head -1
echo "源文件数: $(wc -l < build/sources.txt)"
javac --release 17 -encoding UTF-8 -d build/classes @build/sources.txt
echo "javac --release 17: OK"
echo

echo "== 执行测试 =="
# Windows 控制台默认 GBK，显式指定 stdout/stderr 为 UTF-8，保证中文用例名可读
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 \
  -cp build/classes com.yantuji.diagnose.DiagnosisEngineTest | tee build/test-output.txt
echo

echo "== 验收对照：源码约束扫描 =="
# plan.md §6.2 / §11、proposal.md §9 约束 2：求值器不感知具体规则，
# 内置规则名只允许出现在规则数据文件（RuleSet / SeedData）中。
RULES='HIGH_HOURS_LOW_DONE|SUBJECT_SILENT|CHAPTER_ERROR_PILE|EXAM_RATE_DROP'
count_in() { { grep -E -o "$RULES" "$@" 2>/dev/null || true; } | wc -l | tr -d ' '; }
DIR=src/main/java/com/yantuji/diagnose

CORE=$(count_in "$DIR/DiagnosisEngine.java" "$DIR/MetricResolver.java")
CHAIN=$(find "$DIR" -name '*.java' ! -name 'RuleSet.java' ! -name 'SeedData.java' -print)
CHAIN_HITS=$(count_in $CHAIN)
DATA_HITS=$(count_in "$DIR/RuleSet.java" "$DIR/SeedData.java")
echo "DiagnosisEngine + MetricResolver 中 rule_code 出现次数 = $CORE (期望 0)"
echo "求值链其余 14 个文件中 rule_code 出现次数 = $CHAIN_HITS (期望 0，含注释)"
echo "规则数据文件 RuleSet + SeedData 中规则名字面量 = $DATA_HITS (期望 4)"
if [ "$CORE" -ne 0 ] || [ "$CHAIN_HITS" -ne 0 ] || [ "$DATA_HITS" -ne 4 ]; then
  echo "RESULT: SOURCE CONSTRAINT VIOLATED"
  exit 1
fi
echo "RESULT: SOURCE CONSTRAINT OK"
