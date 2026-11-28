package com.airesearch.mapper;

import com.airesearch.config.MapStructConfig;
import com.airesearch.dto.NotificationResponse;
import com.airesearch.entity.Notification;
import org.mapstruct.Mapper;

@Mapper(config = MapStructConfig.class)
public interface NotificationMapper {

    NotificationResponse toResponse(Notification notification);
}
