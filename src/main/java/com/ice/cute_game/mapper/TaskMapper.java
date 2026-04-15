package com.ice.cute_game.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ice.cute_game.entity.Task;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TaskMapper extends BaseMapper<Task> {}