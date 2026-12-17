package com.example.springaidemo.tool;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.springaidemo.entity.DateActivity;
import com.example.springaidemo.entity.DateMemo;
import com.example.springaidemo.entity.DatePlace;
import com.example.springaidemo.mapper.DateActivityMapper;
import com.example.springaidemo.mapper.DateMemoMapper;
import com.example.springaidemo.mapper.DatePlaceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 约会助手的三个工具，供大模型在对话中自动调用：
 *   1. 查询约会地点
 *   2. 查询约会项目
 *   3. 生成约会备忘录
 *
 * @Tool 的 description 会被模型读取，用来判断"什么时候该调用这个工具"，
 * 所以描述要写清楚用途；@ToolParam 的 description 告诉模型每个参数该填什么。
 */
@Component
@RequiredArgsConstructor
public class DateTools {

    private final DatePlaceMapper placeMapper;
    private final DateActivityMapper activityMapper;
    private final DateMemoMapper memoMapper;

    /** 工具 1：查询可选的约会地点 */
    @Tool(description = "查询可选的约会地点列表。当用户询问去哪约会、有什么地点可选、想找约会场所时调用，返回所有地点的名称、城市、类别、氛围和人均消费。")
    public String queryDatePlaces() {
        List<DatePlace> places = placeMapper.selectList(new LambdaQueryWrapper<DatePlace>());
        if (places.isEmpty()) {
            return "目前暂无可选的约会地点数据。";
        }
        return places.stream().map(p -> {
            StringBuilder sb = new StringBuilder();
            sb.append("- ").append(p.getName());
            if (p.getCity() != null) sb.append("（").append(p.getCity()).append("）");
            if (p.getCategory() != null) sb.append(" [类别: ").append(p.getCategory()).append("]");
            if (p.getAtmosphere() != null) sb.append(" [氛围: ").append(p.getAtmosphere()).append("]");
            if (p.getAvgCost() != null) sb.append(" 人均").append(p.getAvgCost()).append("元");
            if (p.getDescription() != null) sb.append("：").append(p.getDescription());
            return sb.toString();
        }).collect(Collectors.joining("\n"));
    }

    /** 工具 2：查询可选的约会项目*/
    @Tool(description = "查询可选的约会项目/活动列表。当用户询问约会做什么、有什么活动项目、想找约会安排时调用，返回所有项目的名称、类别、时长和介绍。")
    public String queryDateActivities() {
        List<DateActivity> activities = activityMapper.selectList(new LambdaQueryWrapper<DateActivity>());
        if (activities.isEmpty()) {
            return "目前暂无可选的约会项目数据。";
        }
        return activities.stream().map(a -> {
            StringBuilder sb = new StringBuilder();
            sb.append("- ").append(a.getName());
            if (a.getCategory() != null) sb.append(" [类别: ").append(a.getCategory()).append("]");
            if (a.getDuration() != null) sb.append(" [时长: ").append(a.getDuration()).append("]");
            if (a.getIndoor() != null) sb.append(a.getIndoor() == 1 ? " [室内]" : " [室外]");
            if (a.getDescription() != null) sb.append("：").append(a.getDescription());
            return sb.toString();
        }).collect(Collectors.joining("\n"));
    }

    /**
     * 工具 3：保存约会备忘录。当对话最后敲定了约会安排时调用，把最终信息存库。
     */
    @Tool(description = "保存最终敲定的约会信息到备忘录。当用户确认了约会安排（选好了地点和项目、定下了时间）时调用，把结果记录下来。只在信息基本确定后调用，不要在中途讨论时调用。")
    public String saveDateMemo(
            @ToolParam(description = "最终选定的约会地点名称") String place,
            @ToolParam(description = "最终选定的约会项目名称") String activity,
            @ToolParam(description = "约定的时间，如 本周六下午三点", required = false) String appointmentTime,
            @ToolParam(description = "其他需要备注的信息", required = false) String notes,
            ToolContext toolContext) {

        DateMemo memo = new DateMemo();
        memo.setPlace(place);
        memo.setActivity(activity);
        memo.setAppointmentTime(appointmentTime);
        memo.setNotes(notes);
        if (toolContext != null && toolContext.getContext().get("chatId") != null) {
            memo.setChatId(String.valueOf(toolContext.getContext().get("chatId")));
        }
        memoMapper.insert(memo);

        return "约会备忘录已保存成功（编号 " + memo.getId() + "）：地点=" + place
                + "，项目=" + activity
                + (appointmentTime != null ? "，时间=" + appointmentTime : "");
    }
}
