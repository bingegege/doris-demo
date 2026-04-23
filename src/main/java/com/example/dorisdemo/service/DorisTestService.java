package com.example.dorisdemo.service;


import com.example.dorisdemo.entity.TransactionStatement;
import com.example.dorisdemo.generator.TransactionDataGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.*;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
public class DorisTestService {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private TransactionDataGenerator dataGenerator;

    @Autowired
    private StreamLoadService streamLoadService;

    @Value("${doris.batch-size:100000}")
    private int batchSize;

//    @Value("${doris.mock-data-count:100000000}")
//    private long mockDataCount;

//    @Value("${doris.new-project-id:999999}")
//    private long newProjectId;

    /**
     * 阶段1：模拟写入历史流水数据（使用 Stream Load）
     * Stream Load 性能远优于 JDBC 批量插入，适合大数据量导入
     */
    public void mockHistoricalData(long mockDataCount) {
        log.info("开始使用 Stream Load 模拟生成{}条历史流水数据...", mockDataCount);

        Instant start = Instant.now();
        long totalInserted = 0;

        try (Connection connection = dataSource.getConnection()) {
            // 获取当前最大ID，确保新插入的数据ID不冲突
            long maxId = getMaxId(connection);
            long startId = maxId + 1;

            // 分批次使用 Stream Load 导入
            for (long batchStart = startId; batchStart < startId + mockDataCount; batchStart += batchSize) {
                int currentBatchSize = (int) Math.min(batchSize, startId + mockDataCount - batchStart);

                // 生成当前批次数据（使用随机项目ID 1-1000）
                List<TransactionStatement> batch = dataGenerator.generateBatch(
                        batchStart, currentBatchSize,
                        ThreadLocalRandom.current().nextLong(1, 1001)
                );

                // 转换为 CSV 格式
                String csvData = convertToCsv(batch);

                // 执行 Stream Load
                StreamLoadService.StreamLoadResult result = streamLoadService.loadCsv(csvData);
                
                if (result.getLoadedRows() != null) {
                    totalInserted += result.getLoadedRows();
                }

                // 进度日志
                if (batchStart % (batchSize * 10) == startId || batchStart == startId) {
                    double progress = (double) totalInserted / mockDataCount * 100;
                    Instant currentTime = Instant.now();
                    Duration elapsed = Duration.between(start, currentTime);
                    long speed = elapsed.getSeconds() > 0 ? totalInserted / elapsed.getSeconds() : 0;
                    
                    log.info("插入进度: {}/{} ({:.2f}%), 当前速度: {} 条/秒",
                            totalInserted, mockDataCount, progress, speed);
                }
            }

            Instant end = Instant.now();
            Duration duration = Duration.between(start, end);

            log.info("历史数据插入完成！");
            log.info("总记录数: {}", totalInserted);
            log.info("总耗时: {} 秒", duration.getSeconds());
            log.info("平均插入速度: {} 条/秒",
                    duration.getSeconds() > 0 ? totalInserted / duration.getSeconds() : 0);

        } catch (SQLException e) {
            log.error("插入历史数据失败", e);
            throw new RuntimeException("插入历史数据失败", e);
        }
    }

    /**
     * 阶段2：插入新项目的一批流水数据（使用 Stream Load）
     */
    public void insertNewProjectData(long newProjectId, int newDataCount) {
        log.info("开始使用 Stream Load 插入新项目（ID={}）的{}条流水数据...", newProjectId, newDataCount);

        Instant start = Instant.now();

        try (Connection connection = dataSource.getConnection()) {
            // 获取当前最大ID
            long maxId = getMaxId(connection);

            // 生成新项目数据
            List<TransactionStatement> newData = dataGenerator.generateBatch(
                    maxId + 1, newDataCount, newProjectId
            );

            // 转换为 CSV 格式
            String csvData = convertToCsv(newData);

            // 执行 Stream Load
            StreamLoadService.StreamLoadResult result = streamLoadService.loadCsv(csvData);

            Instant end = Instant.now();
            Duration duration = Duration.between(start, end);

            log.info("新项目数据插入完成！");
            log.info("插入记录数: {}", result.getLoadedRows());
            log.info("插入耗时: {} 毫秒", duration.toMillis());
            log.info("插入速度: {} 条/秒",
                    duration.toMillis() > 0 ? newDataCount / (duration.toMillis() / 1000.0) : 0);

        } catch (SQLException e) {
            log.error("插入新项目数据失败", e);
            throw new RuntimeException("插入新项目数据失败", e);
        }
    }

    /**
     * 阶段3：查询新项目近一年美食消费，并打印查询时间
     */
    public void queryFoodConsumption(long newProjectId) {
        log.info("开始查询项目{}近一年的美食消费...", newProjectId);

        Instant start = Instant.now();

        String sql = """
            SELECT 
                project_id,
                COUNT(*) AS transaction_count,
                SUM(amount) AS total_food_expense,
                AVG(amount) AS avg_food_expense
            FROM transaction_statement
            WHERE project_id = ?
              AND dt >= DATE_SUB(CURRENT_DATE, INTERVAL 1 YEAR)
              AND category = '美食'
              AND array_contains(hit_tag_ids, 100)
              AND amount < 0
            GROUP BY project_id
            """;

        try (Connection connection = dataSource.getConnection();
                PreparedStatement pstmt = connection.prepareStatement(sql)) {

            pstmt.setLong(1, newProjectId);

            try (ResultSet rs = pstmt.executeQuery()) {
                Instant end = Instant.now();
                Duration duration = Duration.between(start, end);

                log.info("查询完成！");
                log.info("查询耗时: {} 毫秒", duration.toMillis());

                if (rs.next()) {
                    long projectId = rs.getLong("project_id");
                    long transactionCount = rs.getLong("transaction_count");
                    BigDecimal totalExpense = rs.getBigDecimal("total_food_expense");
                    BigDecimal avgExpense = rs.getBigDecimal("avg_food_expense");

                    log.info("查询结果：");
                    log.info("  项目ID: {}", projectId);
                    log.info("  美食消费笔数: {}", transactionCount);
                    log.info("  美食总消费: {}", totalExpense);
                    log.info("  平均每笔消费: {}", avgExpense);
                } else {
                    log.info("未找到符合条件的记录");
                }
            }

        } catch (SQLException e) {
            log.error("查询美食消费失败", e);
            throw new RuntimeException("查询美食消费失败", e);
        }
    }

    /**
     * 获取当前最大ID（用于续接插入）
     */
    private long getMaxId(Connection connection) throws SQLException {
        String sql = "SELECT MAX(id) as max_id FROM transaction_statement";
        try (Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getLong("max_id");
            }
            return 0;
        }
    }

    /**
     * 将 TransactionStatement 列表转换为 CSV 格式字符串
     * CSV 格式：id,project_id,customer_id,transaction_time,amount,merchant,category,hit_tag_ids,dt
     */
    private String convertToCsv(List<TransactionStatement> transactions) {
        StringBuilder csv = new StringBuilder();
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        
        for (int i = 0; i < transactions.size(); i++) {
            TransactionStatement t = transactions.get(i);
            
            // 处理数组字段，转换为 Doris 数组格式 [1,2,3]
            String tagIdsStr = "[]";
            if (t.getHitTagIds() != null && !t.getHitTagIds().isEmpty()) {
                tagIdsStr = t.getHitTagIds().toString();
            }
            
            // 构建 CSV 行
            csv.append(t.getId()).append(",")
               .append(t.getProjectId()).append(",")
               .append(t.getCustomerId()).append(",")
               .append(t.getTransactionTime().format(timeFormatter)).append(",")
               .append(t.getAmount()).append(",")
               .append(escapeCsvField(t.getMerchant())).append(",")
               .append(escapeCsvField(t.getCategory())).append(",")
               .append(tagIdsStr).append(",")
               .append(t.getDt());
            
            // 添加换行符（最后一行除外）
            if (i < transactions.size() - 1) {
                csv.append("\n");
            }
        }
        
        return csv.toString();
    }

    /**
     * 转义 CSV 字段中的特殊字符
     */
    private String escapeCsvField(String field) {
        if (field == null) {
            return "";
        }
        // 如果包含逗号、引号或换行符，需要用引号包裹
        if (field.contains(",") || field.contains("\"") || field.contains("\n")) {
            return "\"" + field.replace("\"", "\"\"") + "\"";
        }
        return field;
    }

    /**
     * 完整测试流程
     */
    public void runCompleteTest() {
        log.info("=== 开始Doris亿级数据性能测试 ===");

        // 阶段1：模拟历史数据（可以注释掉，如果已经存在数据）
        // mockHistoricalData();

        // 阶段2：插入新项目数据
        insertNewProjectData(2,100000);  // 插入10万条新项目数据

        // 阶段3：查询性能测试
        queryFoodConsumption(222);

        log.info("=== 测试完成 ===");
    }
}

