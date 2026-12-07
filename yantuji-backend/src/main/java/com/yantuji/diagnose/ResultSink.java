package com.yantuji.diagnose;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** FR-08-03 / BR-05：结果仓储。trySave 返回 false 表示幂等键已存在，本次不新增。 */
public interface ResultSink {

    boolean trySave(DiagnosisResult result);

    List<DiagnosisResult> findAll();

    /** 诊断页默认读当前用户当业务日的结果；内存实现按 findAll 过滤。 */
    default List<DiagnosisResult> findByUser(String userId, LocalDate studyDate) {
        return findAll().stream()
                .filter(r -> userId.equals(r.userId()))
                .filter(r -> studyDate == null || studyDate.equals(r.studyDate()))
                .toList();
    }

    /** 本切片用内存实现代替 diagnose_result 表；真实工程替换为 Mapper + 唯一索引。 */
    final class InMemory implements ResultSink {

        private final Map<String, DiagnosisResult> store = new LinkedHashMap<>();

        @Override
        public boolean trySave(DiagnosisResult result) {
            String key = result.idempotencyKey();
            if (store.containsKey(key)) {
                return false;
            }
            store.put(key, result);
            return true;
        }

        @Override
        public List<DiagnosisResult> findAll() {
            return new ArrayList<>(store.values());
        }
    }
}
