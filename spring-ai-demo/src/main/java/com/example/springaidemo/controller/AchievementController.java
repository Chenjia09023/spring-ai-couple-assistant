package com.example.springaidemo.controller;

import com.example.springaidemo.common.Result;
import com.example.springaidemo.constants.AchievementCatalog.Item;
import com.example.springaidemo.entity.AchievementCheckin;
import com.example.springaidemo.service.AchievementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 成就接口：/api/achievements。清单是静态的，打卡记录存数据库。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/achievements")
public class AchievementController {

    private final AchievementService service;

    /** 100 件小事的清单 */
    @GetMapping("/catalog")
    public Result<List<Item>> catalog() {
        return Result.ok(service.catalog());
    }

    /** 已完成的打卡记录 */
    @GetMapping("/checkins")
    public Result<List<AchievementCheckin>> checkins() {
        return Result.ok(service.checkins());
    }

    /** 打卡：code 是清单编号，doneDate 不传就取今天 */
    @PostMapping("/checkin")
    public ResponseEntity<Result<AchievementCheckin>> checkin(
            @RequestParam String code,
            @RequestParam(required = false) String doneDate,
            @RequestParam(required = false) String note) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Result.ok(service.checkin(code, doneDate, note)));
    }

    /** 撤销打卡 */
    @DeleteMapping("/checkin/{code}")
    public ResponseEntity<Void> undo(@PathVariable String code) {
        service.undo(code);
        return ResponseEntity.noContent().build();
    }
}
