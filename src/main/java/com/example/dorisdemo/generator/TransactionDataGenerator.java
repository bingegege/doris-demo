package com.example.dorisdemo.generator;

import com.example.dorisdemo.entity.TransactionStatement;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class TransactionDataGenerator {

    private static final String[] CATEGORIES = {
            "美食", "交通", "住宿", "购物", "娱乐",
            "办公", "医疗", "教育", "其他"
    };

    private static final String[] MERCHANTS = {
            "海底捞", "星巴克", "麦当劳", "肯德基", "必胜客",
            "美团外卖", "饿了么", "滴滴出行", "携程", "京东"
    };

    // 美食消费的标签ID（假设为100）
    private static final int FOOD_TAG_ID = 100;

    /**
     * 生成单条模拟流水数据
     */
    public TransactionStatement generateTransaction(long id, long projectId) {
        TransactionStatement transaction = new TransactionStatement();
        transaction.setId(id);
        transaction.setProjectId(projectId);
        transaction.setCustomerId(ThreadLocalRandom.current().nextLong(1000000L));

        // 生成随机时间（近2年内）
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime randomTime = now.minusDays(ThreadLocalRandom.current().nextInt(730));
        transaction.setTransactionTime(randomTime);
        transaction.setDt(randomTime.toLocalDate());

        // 生成金额（-10000到-1之间的支出）
        double amount = -ThreadLocalRandom.current().nextDouble(1, 10000);
        transaction.setAmount(BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP));

        // 随机类别
        String category = CATEGORIES[ThreadLocalRandom.current().nextInt(CATEGORIES.length)];
        transaction.setCategory(category);
        transaction.setMerchant(MERCHANTS[ThreadLocalRandom.current().nextInt(MERCHANTS.length)]);

        // 模拟打标结果：30%的概率命中美食标签
        List<Integer> hitTagIds = new ArrayList<>();
        if ("美食".equals(category) && ThreadLocalRandom.current().nextDouble() < 0.3) {
            hitTagIds.add(FOOD_TAG_ID);
        }
        // 随机添加其他标签
        // 随机生成10到100个额外的标签ID
        int extraTagCount = ThreadLocalRandom.current().nextInt(10, 101);
        for (int i = 0; i < extraTagCount; i++) {
            hitTagIds.add(ThreadLocalRandom.current().nextInt(200, 300));
        }
        transaction.setHitTagIds(hitTagIds);

        return transaction;
    }

    /**
     * 批量生成数据
     */
    public List<TransactionStatement> generateBatch(long startId, int batchSize, long projectId) {
        List<TransactionStatement> batch = new ArrayList<>(batchSize);
        for (int i = 0; i < batchSize; i++) {
            batch.add(generateTransaction(startId + i, projectId));
        }
        return batch;
    }
}
