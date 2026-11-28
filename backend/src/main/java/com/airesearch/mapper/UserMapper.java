package com.airesearch.mapper;

import com.airesearch.config.MapStructConfig;
import com.airesearch.dto.UserResponse;
import com.airesearch.entity.User;
import org.mapstruct.Mapper;

@Mapper(config = MapStructConfig.class)
public interface UserMapper {

    UserResponse toResponse(User user);
}
