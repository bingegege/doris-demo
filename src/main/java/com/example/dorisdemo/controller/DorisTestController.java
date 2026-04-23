package com.example.dorisdemo.controller;


import com.example.dorisdemo.service.DorisTestService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/doris-test")
public class DorisTestController {

    @Autowired
    private DorisTestService dorisTestService;

    @PostMapping("/mock-historical")
    public String mockHistoricalData(@RequestParam long count) {
        dorisTestService.mockHistoricalData(count);
        return "历史数据模拟完成";
    }

    @PostMapping("/insert-new-project")
    public String insertNewProjectData(@RequestParam long newProjectId, @RequestParam(defaultValue =
            "100000") int count) {
        dorisTestService.insertNewProjectData(newProjectId, count);
        return "新项目数据插入完成";
    }

    @GetMapping("/query-food")
    public String queryFoodConsumption(@RequestParam long projectId) {
        dorisTestService.queryFoodConsumption(projectId);
        return "美食消费查询完成";
    }

    @PostMapping("/run-complete-test")
    public String runCompleteTest() {
        dorisTestService.runCompleteTest();
        return "完整测试流程执行完成";
    }
}

