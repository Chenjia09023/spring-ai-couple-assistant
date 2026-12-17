package com.example.springaidemo.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.springaidemo.common.BusinessException;
import com.example.springaidemo.constants.AchievementCatalog;
import com.example.springaidemo.constants.AchievementCatalog.Item;
import com.example.springaidemo.entity.AchievementCheckin;
import com.example.springaidemo.mapper.AchievementCheckinMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/** 成就打卡业务层：清单来自 AchievementCatalog，打卡记录存数据库 */
@Service
@RequiredArgsConstructor
public class AchievementService {

    private final AchievementCheckinMapper mapper;

    public List<Item> catalog() {
        return AchievementCatalog.ITEMS;
    }

    public List<AchievementCheckin> checkins() {
        return mapper.selectList(new LambdaQueryWrapper<AchievementCheckin>()
                .orderByDesc(AchievementCheckin::getDoneDate));
    }

    public AchievementCheckin checkin(String code, String dateText, String note) {
        if (!AchievementCatalog.contains(code)) {
            throw new BusinessException("成就不存在");
        }
        LambdaQueryWrapper<AchievementCheckin> exists = new LambdaQueryWrapper<AchievementCheckin>()
                .eq(AchievementCheckin::getAchievementCode, code);
        if (mapper.selectOne(exists) != null) {
            throw new BusinessException("这一件已经打卡过了");
        }

        LocalDate date;
        try {
            date = (dateText == null || dateText.isBlank())
                    ? LocalDate.now() : LocalDate.parse(dateText);
        } catch (Exception e) {
            throw new BusinessException("日期格式应为 YYYY-MM-DD");
        }

        AchievementCheckin record = new AchievementCheckin();
        record.setAchievementCode(code);
        record.setDoneDate(date);
        record.setNote(note);
        mapper.insert(record);
        return record;
    }

    public void undo(String code) {
        int deleted = mapper.delete(new LambdaQueryWrapper<AchievementCheckin>()
                .eq(AchievementCheckin::getAchievementCode, code));
        if (deleted == 0) {
            throw new BusinessException(404, "还没有打卡");
        }
    }
}
