package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.Announcements;
import com.food.expiring.mapper.AnnouncementsMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/announcements")

public class AnnouncementController {

    private final AnnouncementsMapper announcementsMapper;

    public AnnouncementController(AnnouncementsMapper announcementsMapper) {
        this.announcementsMapper = announcementsMapper;
    }

    @GetMapping
    public Result<List<Announcements>> list() {
        List<Announcements> list = announcementsMapper.selectList(
                new QueryWrapper<Announcements>()
                        .orderByDesc("publish_time")
        );
        return Result.success(list);
    }

    @GetMapping("/{id}")
    public Result<Announcements> getById(@PathVariable Long id) {
        Announcements announcement = announcementsMapper.selectById(id);
        return Result.success(announcement);
    }
}
