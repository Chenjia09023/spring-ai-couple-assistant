package com.example.springaidemo.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.springaidemo.common.BusinessException;
import com.example.springaidemo.entity.Anniversary;
import com.example.springaidemo.mapper.AnniversaryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** 纪念日业务层：校验 + Mapper 读写 */
@Service
@RequiredArgsConstructor
public class AnniversaryService {

    private final AnniversaryMapper mapper;

    public List<Anniversary> list() {
        return mapper.selectList(new LambdaQueryWrapper<Anniversary>()
                .orderByAsc(Anniversary::getEventDate));
    }

    public Anniversary create(Anniversary anniversary) {
        validate(anniversary);
        anniversary.setId(null);
        mapper.insert(anniversary);
        return anniversary;
    }

    public Anniversary update(long id, Anniversary anniversary) {
        validate(anniversary);
        anniversary.setId(id);
        if (mapper.updateById(anniversary) == 0) {
            throw new BusinessException(404, "纪念日不存在");
        }
        return mapper.selectById(id);
    }

    public void delete(long id) {
        if (mapper.deleteById(id) == 0) {
            throw new BusinessException(404, "纪念日不存在");
        }
    }

    private void validate(Anniversary a) {
        if (a == null || a.getTitle() == null || a.getTitle().isBlank()) {
            throw new BusinessException("名称不能为空");
        }
        if (a.getEventDate() == null) {
            throw new BusinessException("日期不能为空");
        }
        a.setTitle(a.getTitle().trim());
        if (a.getRepeatYearly() == null) a.setRepeatYearly(false);
    }
}
