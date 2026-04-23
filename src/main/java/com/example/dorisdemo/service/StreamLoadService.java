package com.example.dorisdemo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

/**
 * Doris Stream Load 服务
 * 用于高性能数据导入
 */
@Slf4j
@Service
public class StreamLoadService {

    @Value("${doris.stream-load.fe-host}")
    private String feHost;

    @Value("${doris.stream-load.fe-http-port}")
    private int feHttpPort;

    @Value("${doris.stream-load.database}")
    private String database;

    @Value("${doris.stream-load.table}")
    private String table;

    @Value("${doris.stream-load.username}")
    private String username;

    @Value("${doris.stream-load.password:}")
    private String password;

    @Value("${doris.stream-load.timeout:600}")
    private int timeout;

    @Value("${doris.stream-load.max-filter-ratio:0.0}")
    private double maxFilterRatio;

    @Value("${doris.stream-load.parallel-fragment-exec-instance-num:4}")
    private int parallelFragmentNum;

    @Autowired
    private RestTemplate restTemplate;
    
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 执行 Stream Load 导入 CSV 格式数据
     *
     * @param csvData CSV 格式的数据字符串
     * @return 导入结果
     */
    public StreamLoadResult loadCsv(String csvData) {
        return loadData(csvData, "csv");
    }

    /**
     * 执行 Stream Load 导入 JSON 格式数据
     *
     * @param jsonData JSON 格式的数据字符串
     * @return 导入结果
     */
    public StreamLoadResult loadJson(String jsonData) {
        return loadData(jsonData, "json");
    }

    /**
     * 通用的 Stream Load 方法
     *
     * @param data   数据内容
     * @param format 数据格式 (csv/json)
     * @return 导入结果
     */
    private StreamLoadResult loadData(String data, String format) {
        String url = String.format("http://%s:%d/api/%s/%s/_stream_load",
                feHost, feHttpPort, database, table);

        try {
            // 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.TEXT_PLAIN);
            headers.set("Expect", "100-continue");
            headers.set("format", format);
            headers.set("strip_outer_array", "false");
            headers.set("max_filter_ratio", String.valueOf(maxFilterRatio));
            headers.set("timeout", String.valueOf(timeout));
            headers.set("parallel_fragment_exec_instance_num", String.valueOf(parallelFragmentNum));

            // CSV 格式需要指定列名
            if ("csv".equals(format)) {
                headers.set("columns", "id,project_id,customer_id,transaction_time,amount,merchant,category,hit_tag_ids,dt");
                headers.set("column_separator", ",");
                headers.set("line_delimiter", "\n");
            }

            // 添加认证信息
            String auth = username + ":" + password;
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + encodedAuth);

            // 发送请求
            HttpEntity<String> entity = new HttpEntity<>(data, headers);
            String response = restTemplate.postForObject(url, entity, String.class);

            // 解析响应
            StreamLoadResult result = objectMapper.readValue(response, StreamLoadResult.class);

            if (result.getStatus() != null && result.getStatus().equals("Success")) {
                log.info("Stream Load 成功! 加载行数: {}, 耗时: {}ms",
                        result.getLoadedRows(), result.getDurationMs());
            } else {
                log.error("Stream Load 失败! 状态: {}, 错误信息: {}",
                        result.getStatus(), result.getErrorMsg());
            }

            return result;

        } catch (Exception e) {
            log.error("Stream Load 异常", e);
            throw new RuntimeException("Stream Load 失败", e);
        }
    }

    /**
     * Stream Load 响应结果
     */
    @Data
    public static class StreamLoadResult {
        private String status;
        private String errorMsg;
        private Long loadedRows;
        private Long filteredRows;
        private Long unselectedRows;
        private Long durationMs;
        private Map<String, Object> summary;
    }
}
