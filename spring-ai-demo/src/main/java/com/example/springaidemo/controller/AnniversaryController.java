package com.example.springaidemo.controller;

import com.example.springaidemo.common.Result;
import com.example.springaidemo.entity.Anniversary;
import com.example.springaidemo.service.AnniversaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 纪念日接口：/api/anniversaries */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/anniversaries")
public class AnniversaryController {

    private final AnniversaryService service;

    @GetMapping
    public Result<List<Anniversary>> list() {
        return Result.ok(service.list());
    }

    @PostMapping
    public ResponseEntity<Result<Anniversary>> create(@RequestBody Anniversary anniversary) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Result.ok(service.create(anniversary)));
    }

    @PutMapping("/{id}")
    public Result<Anniversary> update(@PathVariable long id, @RequestBody Anniversary anniversary) {
        return Result.ok(service.update(id, anniversary));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
